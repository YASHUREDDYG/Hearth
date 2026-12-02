package app.hearth.core;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class DefaultHearthLogger_Factory implements Factory<DefaultHearthLogger> {
  @Override
  public DefaultHearthLogger get() {
    return newInstance();
  }

  public static DefaultHearthLogger_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static DefaultHearthLogger newInstance() {
    return new DefaultHearthLogger();
  }

  private static final class InstanceHolder {
    static final DefaultHearthLogger_Factory INSTANCE = new DefaultHearthLogger_Factory();
  }
}
