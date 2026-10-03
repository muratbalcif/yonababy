package com.yonababy.app.di;

import android.content.Context;
import com.yonababy.app.session.TokenStore;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class AppModule_TokenStoreFactory implements Factory<TokenStore> {
  private final Provider<Context> contextProvider;

  public AppModule_TokenStoreFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public TokenStore get() {
    return tokenStore(contextProvider.get());
  }

  public static AppModule_TokenStoreFactory create(Provider<Context> contextProvider) {
    return new AppModule_TokenStoreFactory(contextProvider);
  }

  public static TokenStore tokenStore(Context context) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.tokenStore(context));
  }
}
