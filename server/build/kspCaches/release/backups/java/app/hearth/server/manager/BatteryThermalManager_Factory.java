package app.hearth.server.manager;

import app.hearth.server.notifier.HealthAlertNotifier;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class BatteryThermalManager_Factory implements Factory<BatteryThermalManager> {
  private final Provider<HealthAlertNotifier> healthAlertNotifierProvider;

  private BatteryThermalManager_Factory(Provider<HealthAlertNotifier> healthAlertNotifierProvider) {
    this.healthAlertNotifierProvider = healthAlertNotifierProvider;
  }

  @Override
  public BatteryThermalManager get() {
    return newInstance(healthAlertNotifierProvider.get());
  }

  public static BatteryThermalManager_Factory create(
      Provider<HealthAlertNotifier> healthAlertNotifierProvider) {
    return new BatteryThermalManager_Factory(healthAlertNotifierProvider);
  }

  public static BatteryThermalManager newInstance(HealthAlertNotifier healthAlertNotifier) {
    return new BatteryThermalManager(healthAlertNotifier);
  }
}
