package org.labs.genesis.config.langage.generator.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GenerationTransactionTest {
    @TempDir
    Path location;

    @Test
    void removesAStagingFolderLeftByAKilledProcess() throws Exception {
        Path abandoned = stagingOf("999999999");

        try (GenerationTransaction transaction = new GenerationTransaction()) {
            transaction.stagingFor(location);
        }

        assertThat(abandoned).doesNotExist();
    }

    @Test
    void keepsTheStagingFolderOfAnotherGenerationInThisProcess() throws Exception {
        try (GenerationTransaction running = new GenerationTransaction();
             GenerationTransaction other = new GenerationTransaction()) {
            Path staging = running.stagingFor(location);
            other.stagingFor(location);

            assertThat(staging).exists();
        }
    }

    @Test
    void keepsTheStagingFolderLockedByAnotherProcess() throws Exception {
        Path locked = stagingOf("999999999");
        Process holder = LockHolder.start(locked.resolve(GenerationTransaction.LOCK_FILE));
        try (GenerationTransaction transaction = new GenerationTransaction()) {
            transaction.stagingFor(location);

            assertThat(locked).exists();
        } finally {
            holder.destroyForcibly().waitFor();
        }
    }

    @Test
    void keepsAHiddenFolderThatGenesisDidNotCreate() throws Exception {
        Path unknown = Files.createDirectory(location.resolve(GenerationTransaction.STAGING_PREFIX + "notes"));

        try (GenerationTransaction transaction = new GenerationTransaction()) {
            transaction.stagingFor(location);
        }

        assertThat(unknown).exists();
    }

    @Test
    void neverFollowsLinksWhenCleaning(@TempDir Path outside) throws Exception {
        Path userFile = Files.writeString(outside.resolve("precious.txt"), "à garder");

        try (GenerationTransaction transaction = new GenerationTransaction()) {
            Files.createSymbolicLink(transaction.stagingFor(location).resolve("link"), outside);
        }

        assertThat(userFile).exists();
        assertThat(location).isEmptyDirectory();
    }

    @Test
    void refusesAFolderFilledDuringTheGeneration() throws Exception {
        try (GenerationTransaction transaction = new GenerationTransaction()) {
            prepare(transaction.stagingFor(location), "Library");
            Files.writeString(Files.createDirectory(location.resolve("Library")).resolve("user.txt"), "à garder");

            assertThatThrownBy(transaction::publish).isInstanceOf(IOException.class);
        }

        assertThat(location.resolve("Library")).isDirectoryContaining("glob:**user.txt").isDirectoryNotContaining("glob:**new.txt");
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "un dossier en lecture seule y accepte les déplacements")
    void takesBackPublishedProjectsWhenAnotherCannotBePublished(@TempDir Path readOnly) throws Exception {
        Files.createDirectory(location.resolve("First"));

        try (GenerationTransaction transaction = new GenerationTransaction()) {
            prepare(transaction.stagingFor(location), "First");
            prepare(transaction.stagingFor(readOnly), "Second");
            readOnly.toFile().setWritable(false);

            assertThatThrownBy(transaction::publish).isInstanceOf(IOException.class);

            readOnly.toFile().setWritable(true);
        }

        assertThat(location.resolve("First")).isEmptyDirectory();
        assertThat(readOnly).isEmptyDirectory();
    }

    @Test
    void waitsForTheGenerationToStopBeforeCleaning() throws Exception {
        GenerationTransaction transaction = new GenerationTransaction();
        Path staging = transaction.stagingFor(location);
        Thread generation = new Thread(() -> {
            try (transaction) {
                for (int i = 0; !transaction.isInterrupted(); i++) {
                    Files.createDirectories(staging.resolve("Library/" + i));
                }
                Files.createDirectories(staging.resolve("Library/last"));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        generation.start();

        transaction.interrupt();

        assertThat(generation.join(Duration.ofSeconds(5))).isTrue();
        assertThat(location).isEmptyDirectory();
    }

    private static void prepare(Path staging, String project) throws IOException {
        Files.writeString(Files.createDirectory(staging.resolve(project)).resolve("new.txt"), project);
    }

    private Path stagingOf(String pid) throws IOException {
        Path staging = Files.createDirectory(location.resolve(GenerationTransaction.STAGING_PREFIX + pid + "-test"));
        Files.createFile(staging.resolve(GenerationTransaction.LOCK_FILE));
        Files.writeString(Files.createDirectories(staging.resolve("Library/src")).resolve("Book.java"), "class Book {}");
        return staging;
    }

    /** Autre processus Java qui garde le verrou jusqu'à son arrêt. */
    static class LockHolder {
        static Process start(Path lockFile) throws IOException {
            Process process = new ProcessBuilder(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-cp", System.getProperty("java.class.path"), LockHolder.class.getName(), lockFile.toString())
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            assertThat(process.inputReader().readLine()).isEqualTo("locked");
            return process;
        }

        public static void main(String[] args) throws Exception {
            try (var channel = java.nio.channels.FileChannel.open(Path.of(args[0]), java.nio.file.StandardOpenOption.WRITE)) {
                channel.lock();
                System.out.println("locked");
                Thread.sleep(60_000);
            }
        }
    }
}
