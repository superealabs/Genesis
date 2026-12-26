package org.labs.genesis.config.langage.generator.project;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Prépare des projets dans un dossier caché voisin de leur destination, puis les y déplace en une fois.
 * Sans appel à {@link #publish()}, la fermeture rend la destination à son état initial.
 */
final class GenerationTransaction implements AutoCloseable {
    static final String STAGING_PREFIX = ".genesis-";
    static final String LOCK_FILE = ".genesis-lock";

    private final Map<Path, Staging> stagings = new LinkedHashMap<>();
    private final Deque<Path> createdFolders = new ArrayDeque<>();
    // Ctrl+C dans la CLI : aucun bloc finally ne s'exécute, seul ce crochet peut nettoyer.
    private final Thread shutdownHook = new Thread(this::interrupt, "genesis-generation-rollback");
    private final CountDownLatch closed = new CountDownLatch(1);
    private volatile boolean interrupted;
    private boolean published;

    private record Staging(Path folder, FileChannel lock) {
    }

    private record Move(Path source, Path target, boolean replacesEmptyFolder) {
    }

    GenerationTransaction() {
        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    /** Refuse une destination qui contient déjà quelque chose. */
    static void requireAvailable(Path target) throws IOException {
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS) && !isEmptyFolder(target)) {
            throw new IOException("Le dossier « " + target + " » existe déjà et n'est pas vide. "
                    + "Choisissez un autre nom de projet ou supprimez ce dossier.");
        }
    }

    /** Dossier temporaire qui remplace {@code location} pendant la génération. */
    synchronized Path stagingFor(Path location) throws IOException {
        Path parent = location.toAbsolutePath().normalize();
        Staging staging = stagings.get(parent);
        if (staging == null) {
            createFolders(parent);
            removeAbandonedStagings(parent);
            Path folder = Files.createTempDirectory(parent, ownPrefix());
            FileChannel lock = FileChannel.open(folder.resolve(LOCK_FILE), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            staging = new Staging(folder, lock);
            stagings.put(parent, staging);
            lock.lock();
        }
        return staging.folder();
    }

    /** Déplace tous les projets préparés, ou aucun. */
    synchronized void publish() throws IOException {
        List<Move> moves = new ArrayList<>();
        for (Map.Entry<Path, Staging> entry : stagings.entrySet()) {
            for (Path source : children(entry.getValue().folder())) {
                if (!source.endsWith(LOCK_FILE)) {
                    Path target = entry.getKey().resolve(source.getFileName());
                    requireAvailable(target);
                    moves.add(new Move(source, target, Files.exists(target)));
                }
            }
        }
        Deque<Move> done = new ArrayDeque<>();
        try {
            for (Move move : moves) {
                // Windows refuse de déplacer un dossier sur un dossier existant, même vide.
                Files.deleteIfExists(move.target());
                done.push(move);
                Files.move(move.source(), move.target(), StandardCopyOption.ATOMIC_MOVE);
            }
            published = true;
        } catch (IOException e) {
            takeBack(done, e);
            throw e;
        }
    }

    @Override
    public void close() {
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException e) {
            // Arrêt de la JVM en cours : le crochet attend la fin de ce nettoyage.
        }
        rollBack();
        closed.countDown();
    }

    /** Vrai dès que la JVM s'arrête : la génération doit s'interrompre d'elle-même. */
    boolean isInterrupted() {
        return interrupted;
    }

    /** Laisse la génération s'arrêter avant de nettoyer, sinon elle recréerait les fichiers supprimés. */
    void interrupt() {
        interrupted = true;
        try {
            closed.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        rollBack();
    }

    private synchronized void rollBack() {
        stagings.values().forEach(GenerationTransaction::delete);
        stagings.clear();
        if (!published) {
            createdFolders.forEach(GenerationTransaction::deleteIfEmpty);
        }
        createdFolders.clear();
    }

    private static void takeBack(Deque<Move> moves, IOException cause) {
        for (Move move : moves) {
            try {
                if (Files.exists(move.target(), LinkOption.NOFOLLOW_LINKS)) {
                    Files.move(move.target(), move.source(), StandardCopyOption.ATOMIC_MOVE);
                }
                if (move.replacesEmptyFolder()) {
                    Files.createDirectory(move.target());
                }
            } catch (IOException e) {
                cause.addSuppressed(e);
            }
        }
    }

    private void createFolders(Path folder) throws IOException {
        for (Path missing = folder; missing != null && Files.notExists(missing); missing = missing.getParent()) {
            createdFolders.addLast(missing);
        }
        Files.createDirectories(folder);
    }

    /** Supprime les dossiers laissés par un processus tué : le système a libéré leur verrou. */
    private static void removeAbandonedStagings(Path parent) throws IOException {
        for (Path folder : children(parent)) {
            String name = folder.getFileName().toString();
            Path lockFile = folder.resolve(LOCK_FILE);
            // Ouvrir puis fermer le verrou d'une autre génération de ce processus le libérerait (POSIX).
            if (!name.startsWith(STAGING_PREFIX) || name.startsWith(ownPrefix())
                    || !Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            try {
                FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.WRITE);
                FileLock lock = channel.tryLock();
                if (lock == null) {
                    channel.close();
                } else {
                    delete(new Staging(folder, channel));
                }
            } catch (IOException | OverlappingFileLockException e) {
                // Dossier inaccessible ou encore utilisé : il ne doit pas empêcher cette génération.
            }
        }
    }

    private static String ownPrefix() {
        return STAGING_PREFIX + ProcessHandle.current().pid() + "-";
    }

    /** Supprime le verrou en dernier : un nettoyage incomplet sera repris à la prochaine génération. */
    private static void delete(Staging staging) {
        try (FileChannel lock = staging.lock()) {
            for (Path child : children(staging.folder())) {
                if (!child.endsWith(LOCK_FILE)) {
                    deleteTree(child);
                }
            }
            lock.close();
            Files.deleteIfExists(staging.folder().resolve(LOCK_FILE));
            Files.deleteIfExists(staging.folder());
        } catch (IOException e) {
            // Le projet publié reste valable : la prochaine génération terminera le nettoyage.
        }
    }

    /** Ne suit pas les liens symboliques : rien n'est supprimé hors du dossier temporaire. */
    private static void deleteTree(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (attributes.isRegularFile()) {
                    // Windows refuse de supprimer un fichier en lecture seule, comme les objets Git.
                    file.toFile().setWritable(true);
                }
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path folder, IOException failure) throws IOException {
                if (failure != null) {
                    throw failure;
                }
                Files.delete(folder);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteIfEmpty(Path folder) {
        try {
            if (isEmptyFolder(folder)) {
                Files.delete(folder);
            }
        } catch (IOException e) {
            // Un dossier vide restant est sans conséquence.
        }
    }

    private static boolean isEmptyFolder(Path path) throws IOException {
        return Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS) && children(path).isEmpty();
    }

    private static List<Path> children(Path folder) throws IOException {
        List<Path> children = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            stream.forEach(children::add);
        }
        return children;
    }
}
