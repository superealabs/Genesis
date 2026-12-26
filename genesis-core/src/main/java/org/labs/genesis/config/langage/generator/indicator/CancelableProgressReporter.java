package org.labs.genesis.config.langage.generator.indicator;

import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** Interrompt la génération à la première étape signalée après une annulation. */
public class CancelableProgressReporter implements ProgressReporter {
    private final ProgressReporter delegate;
    private final BooleanSupplier interrupted;

    public CancelableProgressReporter(ProgressReporter delegate, BooleanSupplier interrupted) {
        this.delegate = delegate;
        this.interrupted = interrupted;
    }

    @Override
    public void setText(String text) {
        delegate.setText(text);
        checkCanceled();
    }

    @Override
    public void setText2(String text) {
        delegate.setText2(text);
        checkCanceled();
    }

    @Override
    public void setFraction(double fraction) {
        delegate.setFraction(fraction);
        checkCanceled();
    }

    @Override
    public void setIndeterminate(boolean indeterminate) {
        delegate.setIndeterminate(indeterminate);
    }

    @Override
    public boolean isCanceled() {
        return delegate.isCanceled() || interrupted.getAsBoolean();
    }

    @Override
    public boolean isActive() {
        return delegate.isActive();
    }

    private void checkCanceled() {
        if (isCanceled()) {
            throw new CancellationException("Génération annulée.");
        }
    }
}
