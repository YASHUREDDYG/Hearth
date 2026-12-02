package app.hearth.server.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class TemplateDeploymentRepository_Factory implements Factory<TemplateDeploymentRepository> {
  @Override
  public TemplateDeploymentRepository get() {
    return newInstance();
  }

  public static TemplateDeploymentRepository_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static TemplateDeploymentRepository newInstance() {
    return new TemplateDeploymentRepository();
  }

  private static final class InstanceHolder {
    static final TemplateDeploymentRepository_Factory INSTANCE = new TemplateDeploymentRepository_Factory();
  }
}
