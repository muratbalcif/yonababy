import SwiftUI
import AuthenticationServices

struct OnboardingView: View {
    @Bindable var model: AppModel
    @State private var slide = 0
    @State private var appleNonce: String? = nil
    @Environment(\.dynamicTypeSize) private var typeSize

    private let slides = onboardingSlides

    var body: some View {
        Group {
            switch model.step {
            case .welcome:
                welcome
            case .intro:
                intro
            default:
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        switch model.step {
                        case .login:
                            login
                        case .register:
                            register
                        case .reset:
                            reset
                        case .date:
                            date
                        default:
                            EmptyView()
                        }
                        if let notice = model.notice {
                            Text(notice)
                                .foregroundStyle(YonababyColor.error)
                                .font(YonababyFont.bodySmall)
                        }
                    }
                    .padding(24)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(YonababyColor.background)
    }

    private func artHeight(_ height: CGFloat, welcome: Bool = false) -> CGFloat {
        if typeSize.isAccessibilitySize || height < 480 { return min(120, height * 0.20) }
        return min(welcome ? 280 : 320, height * (welcome ? 0.36 : 0.44))
    }

    private var welcome: some View {
        GeometryReader { geo in
            VStack(spacing: 0) {
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        HStack {
                            Spacer()
                            QuietLink(title: L10n.onboardingviewAtla, enabled: !model.busy) {
                                Task { await model.continueAsGuest() }
                            }
                            .accessibilityIdentifier("onboarding.skip")
                        }
                        onboardingArt("welcome_hero", height: artHeight(geo.size.height, welcome: true))
                            .accessibilityLabel(L10n.onboardingviewAnneVeBebegi)
                            .accessibilityIdentifier("onboarding.welcome.art")
                        Text(L10n.onboardingcompactWelcomeTitle)
                            .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                            .accessibilityIdentifier("onboarding.welcome")
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Text(L10n.onboardingcompactWelcomeBody)
                            .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.muted)
                        if let notice = model.notice {
                            Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
                        }
                    }
                }
                VStack(spacing: 12) {
                    PrimaryButton(title: L10n.onboardingviewYolculugaBasla, enabled: !model.busy) { slide = 0; model.step = .intro }
                    QuietLink(title: L10n.onboardingviewGirisYap, enabled: !model.busy) { model.step = .login }
                }
                .padding(.top, 16)
            }
            .padding(.horizontal, 24)
            .padding(.bottom, 20)
        }
    }

    private var intro: some View {
        let current = min(max(0, slide), slides.count - 1)
        let item = slides[current]
        return GeometryReader { geo in
            VStack(spacing: 0) {
                HStack {
                    Spacer()
                    QuietLink(title: L10n.onboardingviewAtla, enabled: !model.busy) {
                        Task { await model.continueAsGuest() }
                    }
                }
                .padding(.horizontal, 24)
                GeometryReader { viewport in
                    ScrollView {
                        VStack(spacing: 12) {
                            onboardingArt(item.art, height: artHeight(geo.size.height))
                                .accessibilityLabel(item.title)
                                .accessibilityIdentifier("onboarding.art")
                                .padding(.bottom, 12)
                            Text(item.title)
                                .font(YonababyFont.sectionTitle)
                                .foregroundStyle(YonababyColor.ink)
                                .accessibilityIdentifier("onboarding.slide")
                            Text(item.body)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.muted)
                            if !item.note.isEmpty {
                                Text(item.note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
                                    .accessibilityIdentifier("onboarding.spouse")
                            }
                            if let notice = model.notice {
                                Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
                            }
                        }
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 24)
                        .padding(.vertical, 12)
                        .frame(maxWidth: .infinity, minHeight: viewport.size.height)
                    }
                }
                VStack(spacing: 20) {
                    HStack(spacing: 5) {
                        ForEach(slides.indices, id: \.self) { page in
                            Capsule().fill(page == current ? YonababyColor.fuchsia : YonababyColor.fuchsia.opacity(0.20))
                                .frame(width: page == current ? 18 : 6, height: 6)
                        }
                    }
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(L10n.onboardingviewFormattedValue(String(current + 1), String(slides.count)))
                    .accessibilityValue(String(current + 1))
                    .accessibilityIdentifier("onboarding.pages")
                    PrimaryButton(title: current == slides.count - 1 ? L10n.onboardingviewBasla : L10n.onboardingviewIleri, enabled: !model.busy) {
                        if current == slides.count - 1 {
                            Task { await model.continueAsGuest() }
                        } else {
                            slide = current + 1
                        }
                    }
                    .clipShape(Capsule())
                }
                .padding(.horizontal, 24)
                .padding(.vertical, 20)
            }
        }
    }

    @ViewBuilder
    private func onboardingArt(_ name: String, height: CGFloat) -> some View {
        if let art = YonababyArt.image(name) {
            Image(uiImage: art)
                .resizable().scaledToFit()
                .mask {
                    LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: 0.08),
                                           .init(color: .black, location: 0.88), .init(color: .clear, location: 1)],
                                   startPoint: .top, endPoint: .bottom)
                    .mask {
                        LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: 0.08),
                                               .init(color: .black, location: 0.92), .init(color: .clear, location: 1)],
                                       startPoint: .leading, endPoint: .trailing)
                    }
                }
                .frame(height: height)
                .frame(maxWidth: .infinity)
        }
    }

    private var login: some View {
        VStack(alignment: .leading, spacing: 12) {
            QuietLink(title: L10n.hospitalbaglibraryviewGeri, enabled: !model.busy) { model.step = .welcome }
            Image(systemName: "heart.fill")
                .font(.system(size: 34))
                .foregroundStyle(YonababyColor.deepFuchsia)
                .frame(maxWidth: .infinity)
                .padding(.top, 12)
            Text(L10n.onboardingviewYolculugunaHosGeldin)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .frame(maxWidth: .infinity)
                .multilineTextAlignment(.center)
            Text(L10n.onboardingviewBebeginleBiriktirdiginGuzelAnlaraKaldiginYerdenDevamEt)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
                .frame(maxWidth: .infinity)
                .multilineTextAlignment(.center)
            TextField(L10n.onboardingviewEPosta, text: $model.email)
                .accessibilityIdentifier("login.email")
                .textContentType(.username)
                .textInputAutocapitalization(.never)
                .keyboardType(.emailAddress)
                .yonababyField()
            SecureField(L10n.onboardingviewParola, text: $model.password)
                .accessibilityIdentifier("login.password")
                .textContentType(.password)
                .yonababyField()
            HStack {
                Spacer()
                QuietLink(title: L10n.onboardingviewParolamiUnuttum, enabled: !model.busy) { model.step = .reset }
            }
            PrimaryButton(title: L10n.onboardingviewGirisYap, enabled: !model.busy) {
                Task { await model.login() }
            }
            SecondaryButton(title: L10n.onboardingviewGoogleIleGirisYap, enabled: !model.busy) {
                Task { await model.google() }
            }
            .accessibilityIdentifier("auth.google")
            appleSignInButton
            Text(L10n.onboardingviewVeya)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
                .frame(maxWidth: .infinity)
            HStack {
                Spacer()
                QuietLink(title: L10n.onboardingviewHenuzHesabinYokMuKayitOl, enabled: !model.busy) { model.step = .register }
                Spacer()
            }
            HStack {
                Spacer()
                QuietLink(title: L10n.onboardingviewMisafirOlarakDevamEt, enabled: !model.busy) {
                    Task { await model.continueAsGuest() }
                }
                Spacer()
            }
        }
    }

    private var register: some View {
        VStack(alignment: .leading, spacing: 12) {
            QuietLink(title: L10n.hospitalbaglibraryviewGeri, enabled: !model.busy) { model.step = .login }
            Text(L10n.onboardingviewHesabiniOlustur)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(L10n.onboardingviewYolculugunuGuveneSaklamakIcinHesabiniOlustur)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            field(L10n.onboardingviewAdSoyad, text: $model.displayName, identifier: "register.name")
            if !model.googleRegistrationPending {
                field("E-posta", text: $model.email, identifier: "register.email")
            }
            if !model.googleRegistrationPending {
                SecureField(L10n.onboardingviewParola, text: $model.password)
                    .accessibilityIdentifier("register.password")
                    .textContentType(.newPassword)
                    .yonababyField()
                Text(L10n.onboardingviewEnAz12KarakterHarfVeRakamBirlikte)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
            }
            PrimaryButton(title: model.googleRegistrationPending ? L10n.onboardingviewGoogleKaydiniTamamla : L10n.onboardingviewHesapOlustur, enabled: !model.busy) {
                Task {
                    if model.googleRegistrationPending {
                        await model.completeGoogleRegistration()
                    } else {
                        await model.register()
                    }
                }
            }
            if !model.googleRegistrationPending {
                SecondaryButton(title: L10n.onboardingviewGoogleIleKayitOl, enabled: !model.busy) {
                    Task { await model.google() }
                }
                .accessibilityIdentifier("auth.google")
                appleSignInButton
            }
            HStack {
                Spacer()
                QuietLink(title: L10n.onboardingviewZatenHesabinVarMiGirisYap, enabled: !model.busy) { model.step = .login }
                Spacer()
            }
        }
    }

    private var appleSignInButton: some View {
        SignInWithAppleButton(.signIn, onRequest: { request in
            let nonce = AppleSignInNonce.make()
            appleNonce = nonce
            request.requestedScopes = [.fullName, .email]
            request.nonce = AppleSignInNonce.sha256(nonce)
        }, onCompletion: { result in
            guard !model.busy else { return }
            switch result {
            case .success(let authorization):
                guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
                      let tokenData = credential.identityToken,
                      let token = String(data: tokenData, encoding: .utf8),
                      let nonce = appleNonce else {
                    model.notice = L10n.firebaseidentityAppleKimligiDogrulanamadi
                    appleNonce = nil
                    return
                }
                appleNonce = nil
                let name = AppleGivenName.resolve(credential.fullName, user: credential.user, typed: model.displayName)
                Task { await model.apple(identityToken: token, rawNonce: nonce, displayName: name) }
            case .failure(let error):
                appleNonce = nil
                if !AppleAuthorization.isCancel(error) {
                    model.notice = L10n.firebaseidentityAppleIleGirisTamamlanamadiTekrarDeneyebilirsin
                }
            }
        })
        .signInWithAppleButtonStyle(.black)
        .frame(height: 50)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .disabled(model.busy)
        .accessibilityIdentifier("auth.apple")
    }

    private var reset: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(L10n.onboardingviewParolaSifirlama)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(L10n.onboardingviewKayitliAdresAyniGenelYanitiAlirKodE)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            field("E-posta", text: $model.email, identifier: "reset.email")
            PrimaryButton(title: L10n.onboardingviewSifirlamaIste, enabled: !model.busy) {
                Task { await model.requestPasswordReset() }
            }
            field(L10n.onboardingviewSifirlamaKodu, text: $model.resetToken, identifier: "reset.token")
            SecureField(L10n.onboardingviewYeniParola, text: $model.password)
                .accessibilityIdentifier("reset.password")
                .textContentType(.newPassword)
                .yonababyField()
            SecondaryButton(title: L10n.onboardingviewParolayiGuncelle, enabled: !model.busy) {
                Task { await model.confirmPasswordReset() }
            }
            SecondaryButton(title: L10n.onboardingviewGiriseDon, enabled: !model.busy) { model.step = .login }
        }
    }

    private func field(_ title: String, text: Binding<String>, identifier: String) -> some View {
        TextField(title, text: text)
            .accessibilityIdentifier(identifier)
            .textInputAutocapitalization(.never)
            .yonababyField()
    }

    private var pregnancyDateFormatter: DateFormatter {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = .current
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter
    }

    private var pregnancyDateRange: ClosedRange<Date> {
        let today = Calendar.current.startOfDay(for: Date())
        let calendar = Calendar.current
        if model.dateKind == "due" {
            let start = calendar.date(byAdding: .day, value: -13, to: today) ?? today
            let end = calendar.date(byAdding: .day, value: 280, to: today) ?? today
            return start...end
        }
        let start = calendar.date(byAdding: .day, value: -293, to: today) ?? today
        return start...today
    }

    private var pregnancyDateBinding: Binding<Date> {
        Binding(
            get: {
                let parsed = pregnancyDateFormatter.date(from: model.dateText) ?? Date()
                return min(max(parsed, pregnancyDateRange.lowerBound), pregnancyDateRange.upperBound)
            },
            set: { selected in
                model.dateText = pregnancyDateFormatter.string(from: selected)
            }
        )
    }

    private var date: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(L10n.onboardingviewYolculugununBaslangiciniBelirleyelim)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(L10n.onboardingviewBebegininGelisiminiDogruHaftadaTakipEdebilmenIcinBir)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            Picker(L10n.babyviewTarihTuru, selection: $model.dateKind) {
                Text(L10n.babyviewSonAdet).tag("lastPeriod")
                Text(L10n.babyviewTahminiDogum).tag("due")
            }
            .pickerStyle(.segmented)
            DatePicker(
                L10n.babyviewGebelikTarihi,
                selection: pregnancyDateBinding,
                in: pregnancyDateRange,
                displayedComponents: .date
            )
            .datePickerStyle(.graphical)
            .environment(\.locale, L10n.locale)
            .accessibilityIdentifier("pregnancy.date")
            .onAppear {
                if model.dateText.isEmpty {
                    model.dateText = pregnancyDateFormatter.string(from: Date())
                }
            }
            PrimaryButton(title: L10n.onboardingviewTarihiKaydet, enabled: !model.busy) {
                Task { await model.saveDate() }
            }
        }
    }

}
