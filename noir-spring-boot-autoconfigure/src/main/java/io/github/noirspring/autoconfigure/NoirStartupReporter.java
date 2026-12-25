package io.github.noirspring.autoconfigure;

import io.github.noirspring.core.NoirBackendException;
import io.github.noirspring.core.bb.BbCliVerifier;
import io.github.noirspring.core.circuit.CircuitRegistry;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

/**
 * Logs, once the application is ready, whether {@code bb} can be run and which circuits are
 * registered. A missing {@code bb} is a warning, not a startup failure: the application keeps
 * running and verifications raise {@link NoirBackendException} until {@code bb} is installed.
 */
class NoirStartupReporter implements ApplicationListener<ApplicationReadyEvent> {

    private static final Log logger = LogFactory.getLog(NoirStartupReporter.class);

    private final BbCliVerifier verifier;

    private final CircuitRegistry circuits;

    NoirStartupReporter(BbCliVerifier verifier, CircuitRegistry circuits) {
        this.verifier = verifier;
        this.circuits = circuits;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        try {
            String version = verifier.version();
            logger.info("Noir proof verification ready: bb " + version + " ('" + verifier.options().executable()
                    + "'), circuits " + circuits.names() + ", at most "
                    + verifier.options().maxConcurrentVerifications() + " concurrent verifications");
            if (circuits.names().isEmpty()) {
                logger.warn("No Noir circuit registered: declare them under noir.circuits.<name>.verification-key");
            }
        }
        catch (NoirBackendException ex) {
            logger.warn("Barretenberg could not be run (" + ex.getMessage() + "). Proof verifications will fail "
                    + "until bb is installed: put bb on the PATH or set noir.bb.executable. "
                    + "Set noir.bb.check-on-startup=false to skip this check.");
        }
    }
}
