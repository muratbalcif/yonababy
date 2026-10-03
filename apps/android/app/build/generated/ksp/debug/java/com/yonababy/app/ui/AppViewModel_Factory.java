package com.yonababy.app.ui;

import com.yonababy.app.daily.DailyReminder;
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
public final class AppViewModel_Factory implements Factory<AppViewModel> {
  private final Provider<SessionRepository> sessionProvider;

  private final Provider<DailyReminder> dailyReminderProvider;

  public AppViewModel_Factory(Provider<SessionRepository> sessionProvider,
      Provider<DailyReminder> dailyReminderProvider) {
    this.sessionProvider = sessionProvider;
    this.dailyReminderProvider = dailyReminderProvider;
  }

  @Override
  public AppViewModel get() {
    return newInstance(sessionProvider.get(), dailyReminderProvider.get());
  }

  public static AppViewModel_Factory create(Provider<SessionRepository> sessionProvider,
      Provider<DailyReminder> dailyReminderProvider) {
    return new AppViewModel_Factory(sessionProvider, dailyReminderProvider);
  }

  public static AppViewModel newInstance(SessionRepository session, DailyReminder dailyReminder) {
    return new AppViewModel(session, dailyReminder);
  }
}
