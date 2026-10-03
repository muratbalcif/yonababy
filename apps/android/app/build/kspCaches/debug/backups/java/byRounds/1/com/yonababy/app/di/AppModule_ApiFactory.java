package com.yonababy.app.di;

import com.yonababy.app.api.YonababyApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
    "deprecation"
})
public final class AppModule_ApiFactory implements Factory<YonababyApi> {
  @Override
  public YonababyApi get() {
    return api();
  }

  public static AppModule_ApiFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static YonababyApi api() {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.api());
  }

  private static final class InstanceHolder {
    private static final AppModule_ApiFactory INSTANCE = new AppModule_ApiFactory();
  }
}
