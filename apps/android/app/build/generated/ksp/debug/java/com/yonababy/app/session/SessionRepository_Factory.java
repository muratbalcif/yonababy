package com.yonababy.app.session;

import com.yonababy.app.api.YonababyApi;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class SessionRepository_Factory implements Factory<SessionRepository> {
  private final Provider<TokenStore> tokensProvider;

  private final Provider<YonababyApi> apiProvider;

  private final Provider<LocalCache> cacheProvider;

  public SessionRepository_Factory(Provider<TokenStore> tokensProvider,
      Provider<YonababyApi> apiProvider, Provider<LocalCache> cacheProvider) {
    this.tokensProvider = tokensProvider;
    this.apiProvider = apiProvider;
    this.cacheProvider = cacheProvider;
  }

  @Override
  public SessionRepository get() {
    return newInstance(tokensProvider.get(), apiProvider.get(), cacheProvider.get());
  }

  public static SessionRepository_Factory create(Provider<TokenStore> tokensProvider,
      Provider<YonababyApi> apiProvider, Provider<LocalCache> cacheProvider) {
    return new SessionRepository_Factory(tokensProvider, apiProvider, cacheProvider);
  }

  public static SessionRepository newInstance(TokenStore tokens, YonababyApi api,
      LocalCache cache) {
    return new SessionRepository(tokens, api, cache);
  }
}
