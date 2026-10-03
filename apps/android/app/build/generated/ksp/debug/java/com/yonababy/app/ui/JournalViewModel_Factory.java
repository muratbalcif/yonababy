package com.yonababy.app.ui;

import com.yonababy.app.session.SessionRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
    "deprecation"
})
public final class JournalViewModel_Factory implements Factory<JournalViewModel> {
  private final Provider<SessionRepository> sessionProvider;

  public JournalViewModel_Factory(Provider<SessionRepository> sessionProvider) {
    this.sessionProvider = sessionProvider;
  }

  @Override
  public JournalViewModel get() {
    return newInstance(sessionProvider.get());
  }

  public static JournalViewModel_Factory create(Provider<SessionRepository> sessionProvider) {
    return new JournalViewModel_Factory(sessionProvider);
  }

  public static JournalViewModel newInstance(SessionRepository session) {
    return new JournalViewModel(session);
  }
}
