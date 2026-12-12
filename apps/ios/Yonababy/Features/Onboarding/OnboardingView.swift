import SwiftUI
import AuthenticationServices

struct OnboardingView: View {
    @Bindable var model: AppModel
    @State private var slide = 0
    @State private var appleNonce: String? = nil
    @State private var resetSent = false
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
        .background(
            LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
                .ignoresSafeArea()
        )
    }

    private func backButton(_ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: "chevron.left")
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.homeText)
                .frame(width: 48, height: 48)
                .background(YonababyColor.white, in: Circle())
        }
        .buttonStyle(.plain)
        .disabled(model.busy)
        .accessibilityLabel(L10n.hospitalbaglibraryviewGeri)
    }

    private func header(_ title: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            Text(body)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.homeTextSecondary)
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    /// Apple ve Google üstte; e-posta formu "veya" ayracının altında.
    private var orDivider: some View {
        HStack(spacing: 12) {
            Rectangle().fill(YonababyColor.border).frame(height: 1)
            Text(L10n.onboardingviewVeya).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary)
            Rectangle().fill(YonababyColor.border).frame(height: 1)
        }
        .accessibilityHidden(true)
        .padding(.vertical, 4)
    }

    private func centered(_ title: String, _ action: @escaping () -> Void) -> some View {
        QuietLink(title: title, enabled: !model.busy, action: action).frame(maxWidth: .infinity)
    }

    private func artHeight(_ height: CGFloat, welcome: Bool = false) -> CGFloat {
        if typeSize.isAccessibilitySize || height < 480 { return min(120, height * 0.20) }
        return min(welcome ? 340 : 320, height * (welcome ? 0.42 : 0.44))
    }

    private var welcome: some View {
        GeometryReader { geo in
            VStack(spacing: 0) {
                HStack {
                    Spacer()
                    QuietLink(title: L10n.onboardingviewAtla, enabled: !model.busy) {
                        Task { await model.continueAsGuest() }
                    }
                    .accessibilityIdentifier("onboarding.skip")
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        onboardingArt("welcome_hero", height: artHeight(geo.size.height, welcome: true))
                            .accessibilityLabel(L10n.onboardingviewAnneVeBebegi)
                            .accessibilityIdentifier("onboarding.welcome.art")
                        Text(L10n.onboardingcompactWelcomeTitle)
                            .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                            .accessibilityIdentifier("onboarding.welcome")
                            .font(YonababyFont.heroTitle)
                            .foregroundStyle(YonababyColor.homeText)
                        Text(L10n.onboardingcompactWelcomeBody)
                            .multilineTextAlignment(.center).frame(maxWidth: .infinity)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.homeTextSecondary)
                        if let notice = model.notice {
                            Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
                        }
                    }
                    .frame(minHeight: max(0, geo.size.height - 200), alignment: .center)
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
                                .font(YonababyFont.heroTitle)
                                .foregroundStyle(YonababyColor.homeText)
                                .accessibilityIdentifier("onboarding.slide")
                            Text(item.body)
                                .font(YonababyFont.bodyLarge)
                                .foregroundStyle(YonababyColor.homeTextSecondary)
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
        VStack(alignment: .leading, spacing: 14) {
            backButton { model.step = .welcome }
            header(L10n.onboardingviewYolculugunaHosGeldin, L10n.onboardingviewBebeginleBiriktirdiginGuzelAnlaraKaldiginYerdenDevamEt)
                .padding(.bottom, 8)
            appleSignInButton
            SecondaryButton(title: L10n.onboardingviewGoogleIleGirisYap, enabled: !model.busy) {
                Task { await model.google() }
            }
            .accessibilityIdentifier("auth.google")
            orDivider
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
                QuietLink(title: L10n.onboardingviewParolamiUnuttum, enabled: !model.busy) { resetSent = false; model.step = .reset }
            }
            PrimaryButton(title: L10n.onboardingviewGirisYap, enabled: !model.busy) {
                Task { await model.login() }
            }
            centered(L10n.onboardingviewHenuzHesabinYokMuKayitOl) { model.step = .register }
                .padding(.top, 8)
            centered(L10n.onboardingviewMisafirOlarakDevamEt) { Task { await model.continueAsGuest() } }
        }
    }

    private var register: some View {
        VStack(alignment: .leading, spacing: 14) {
            backButton { model.step = .login }
            header(L10n.onboardingviewHesabiniOlustur, L10n.onboardingviewYolculugunuGuveneSaklamakIcinHesabiniOlustur)
                .padding(.bottom, 8)
            if !model.googleRegistrationPending {
                appleSignInButton
                SecondaryButton(title: L10n.onboardingviewGoogleIleKayitOl, enabled: !model.busy) {
                    Task { await model.google() }
                }
                .accessibilityIdentifier("auth.google")
                orDivider
            }
            field(L10n.onboardingviewAdSoyad, text: $model.displayName, identifier: "register.name")
            if !model.googleRegistrationPending {
                field(L10n.onboardingviewEPosta, text: $model.email, identifier: "register.email")
                    .keyboardType(.emailAddress)
                SecureField(L10n.onboardingviewParola, text: $model.password)
                    .accessibilityIdentifier("register.password")
                    .textContentType(.newPassword)
                    .yonababyField()
                Text(L10n.onboardingviewEnAz12KarakterHarfVeRakamBirlikte)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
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
            centered(L10n.onboardingviewZatenHesabinVarMiGirisYap) { model.step = .login }
                .padding(.top, 8)
        }
    }

    private var appleSignInButton: some View {
        SignInWithAppleButton(.continue, onRequest: { request in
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
        .frame(height: 52)
        .clipShape(RoundedRectangle(cornerRadius: 14))
        .disabled(model.busy)
        .accessibilityIdentifier("auth.apple")
    }

    private var reset: some View {
        VStack(alignment: .leading, spacing: 14) {
            backButton { model.step = .login }
            header(L10n.onboardingviewParolaSifirlama, L10n.onboardingviewKayitliAdresAyniGenelYanitiAlirKodE)
                .padding(.bottom, 8)
            field(L10n.onboardingviewEPosta, text: $model.email, identifier: "reset.email")
                .keyboardType(.emailAddress)
            if resetSent {
                field(L10n.onboardingviewSifirlamaKodu, text: $model.resetToken, identifier: "reset.token")
                SecureField(L10n.onboardingviewYeniParola, text: $model.password)
                    .accessibilityIdentifier("reset.password")
                    .textContentType(.newPassword)
                    .yonababyField()
                PrimaryButton(title: L10n.onboardingviewParolayiGuncelle, enabled: !model.busy) {
                    Task { await model.confirmPasswordReset() }
                }
                centered(L10n.onboardingviewSifirlamaIste) { Task { await model.requestPasswordReset() } }
            } else {
                PrimaryButton(title: L10n.onboardingviewSifirlamaIste, enabled: !model.busy) {
                    Task {
                        await model.requestPasswordReset()
                        resetSent = true
                    }
                }
            }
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
                .foregroundStyle(YonababyColor.homeText)
            Text(L10n.onboardingviewBebegininGelisiminiDogruHaftadaTakipEdebilmenIcinBir)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.homeTextSecondary)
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
            .padding(8)
            .homeSurface(radius: 20)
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
