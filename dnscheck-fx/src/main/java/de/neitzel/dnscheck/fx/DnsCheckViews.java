package de.neitzel.dnscheck.fx;

import de.neitzel.fx.injection.NeitzelViewDependencies;
import de.neitzel.fx.view.ViewDependencies;
import de.neitzel.fx.view.ViewObject;
import de.neitzel.injection.ApplicationContext;
import java.util.Optional;
import java.util.Set;

/** Adapts the desktop's controller factories and services to managed FXML views. */
public final class DnsCheckViews {
    /** Static dependency factory. */
    private DnsCheckViews() {}

    /**
     * Preserves the catalog singleton and the per-tab zone controller factory.
     *
     * @param context application or zone context supplying controllers and services
     * @return dependencies for the catalog and zone views
     */
    public static ViewDependencies dependencies(ApplicationContext context) {
        var services = new NeitzelViewDependencies(context, Set.of());
        return new ViewDependencies() {
            /** {@inheritDoc} */
            @Override public boolean isComponent(Class<?> type) { return false; }

            /** {@inheritDoc} */
            @Override public <T> Optional<T> findService(Class<T> type) {
                return services.findService(type);
            }

            /** {@inheritDoc} */
            @Override public <T> ViewObject<T> createViewObject(Class<T> type) {
                return new ViewObject<>(context.getComponent(type), () -> {});
            }
        };
    }
}
