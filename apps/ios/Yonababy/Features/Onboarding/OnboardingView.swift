import AuthenticationServices
import SwiftUI

struct OnboardingView: View {
    @Bindable var model: AppModel
    @State private var slide = 0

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

    private var welcome: some View {
        VStack(alignment: .leading, spacing: 12) {
            if let hero = YonababyArt.image("welcome_hero") {
                Image(uiImage: hero)
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .accessibilityLabel("Anne ve bebeği")
            }
            Text("BİRLİKTE BÜYÜYEN BİR YOLCULUK")
                .font(YonababyFont.badge)
                .tracking(0.8)
                .foregroundStyle(YonababyColor.muted)
            Text("İçindeki mucizeyle tanışmaya hazır mısın?")
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Gebelik yolculuğunu hafta hafta keşfet. Bebeğinin gelişimini takip et, güzel anlarını biriktir ve kendine iyi bak.")
                .font(YonababyFont.caption)
                .lineSpacing(6)
                .foregroundStyle(YonababyColor.muted)
            PrimaryButton(title: "Yolculuğa başla", enabled: !model.busy) { model.step = .intro }
            SecondaryButton(title: "Misafir olarak devam et", enabled: !model.busy) {
                Task { await model.continueAsGuest() }
            }
            QuietLink(title: "Giriş yap", enabled: !model.busy) { model.step = .login }
            if let notice = model.notice {
                Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
            }
        }
        .padding(.horizontal, 24)
        .padding(.bottom, 24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
    }

    private var intro: some View {
        let item = slides[min(slide, slides.count - 1)]
        return GeometryReader { geo in
            VStack(alignment: .leading, spacing: 12) {
                QuietLink(title: "Atla", enabled: !model.busy) {
                    Task { await model.continueAsGuest() }
                }
                .padding(.horizontal, 16)
                if let art = YonababyArt.image(item.art) {
                    Image(uiImage: art)
                        .resizable()
                        .scaledToFill()
                        .frame(maxWidth: .infinity)
                        .frame(height: geo.size.height / 2)
                        .clipped()
                        .clipShape(RoundedRectangle(cornerRadius: 28))
                        .overlay(RoundedRectangle(cornerRadius: 28).stroke(YonababyColor.fuchsiaWash, lineWidth: 1))
                        .padding(.horizontal, 16)
                        .accessibilityLabel(item.title)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        Text(item.title)
                            .font(YonababyFont.sectionTitle)
                            .foregroundStyle(YonababyColor.ink)
                            .accessibilityIdentifier(item.art == "onboarding_family" ? "onboarding.spouse" : "onboarding.slide")
                        Text(item.body)
                            .font(YonababyFont.bodySmall)
                            .lineSpacing(6)
                            .foregroundStyle(YonababyColor.muted)
                            .fixedSize(horizontal: false, vertical: true)
                        if !item.note.isEmpty {
                            Text(item.note)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.ink)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        Text("\(slide + 1) / \(slides.count)")
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                        PrimaryButton(title: slide == slides.count - 1 ? "Başla" : "İleri", enabled: !model.busy) {
                            if slide == slides.count - 1 {
                                Task { await model.continueAsGuest() }
                            } else {
                                slide += 1
                            }
                        }
                    }
                    .padding(16)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }

    private var login: some View {
        VStack(alignment: .leading, spacing: 16) {
            QuietLink(title: "Geri", enabled: !model.busy) { model.step = .welcome }
            Text("Giriş yap")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("E-postan, Google veya Apple ile devam edebilirsin.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            AppleEntry(model: model)
            TextField("E-posta", text: $model.email)
                .accessibilityIdentifier("login.email")
                .textContentType(.username)
                .textInputAutocapitalization(.never)
                .keyboardType(.emailAddress)
                .yonababyField()
            SecureField("Parola", text: $model.password)
                .accessibilityIdentifier("login.password")
                .textContentType(.password)
                .yonababyField()
            SecondaryButton(title: "Google ile giriş yap", enabled: !model.busy) {
                Task { await model.google() }
            }
            Text("veya").font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
            PrimaryButton(title: "Giriş yap", enabled: !model.busy) {
                Task { await model.login() }
            }
            QuietLink(title: "Parolamı unuttum", enabled: !model.busy) { model.step = .reset }
            QuietLink(title: "Hesabın yok mu? Hesap oluştur", enabled: !model.busy) { model.step = .register }
        }
    }

    private var register: some View {
        VStack(alignment: .leading, spacing: 16) {
            QuietLink(title: "Geri", enabled: !model.busy) { model.step = .login }
            Text("Hesabını oluştur")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Yolculuğunu güvene saklamak için hesabını oluştur.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            field("Ad soyad", text: $model.displayName, identifier: "register.name")
            field("E-posta", text: $model.email, identifier: "register.email")
            SecureField("Parola", text: $model.password)
                .accessibilityIdentifier("register.password")
                .textContentType(.newPassword)
                .yonababyField()
            Text("En az 12 karakter; harf ve rakam birlikte.")
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
            AppleEntry(model: model)
            SecondaryButton(title: "Google ile giriş yap", enabled: !model.busy) {
                Task { await model.google() }
            }
            PrimaryButton(title: "Hesap oluştur", enabled: !model.busy) {
                Task { await model.register() }
            }
            QuietLink(title: "Zaten hesabın var mı? Giriş yap", enabled: !model.busy) { model.step = .login }
        }
    }

    private var reset: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Parola sıfırlama")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Kayıtlı adres aynı genel yanıtı alır. Kod e-postadaysa aşağıya yazılır.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            field("E-posta", text: $model.email, identifier: "reset.email")
            PrimaryButton(title: "Sıfırlama iste", enabled: !model.busy) {
                Task { await model.requestPasswordReset() }
            }
            field("Sıfırlama kodu", text: $model.resetToken, identifier: "reset.token")
            SecureField("Yeni parola", text: $model.password)
                .accessibilityIdentifier("reset.password")
                .textContentType(.newPassword)
                .yonababyField()
            SecondaryButton(title: "Parolayı güncelle", enabled: !model.busy) {
                Task { await model.confirmPasswordReset() }
            }
            SecondaryButton(title: "Girişe dön", enabled: !model.busy) { model.step = .login }
        }
    }

    private struct AppleEntry: View {
        @Bindable var model: AppModel
        @State private var rawNonce = ""

        var body: some View {
            SignInWithAppleButton(.signIn) { request in
                let raw = AppleSignInNonce.make()
                rawNonce = raw
                request.requestedScopes = [.fullName, .email]
                request.nonce = AppleSignInNonce.sha256(raw)
            } onCompletion: { result in
                switch result {
                case .failure(let error):
                    if AppleAuthorization.isCancel(error) { return }
                    model.notice = "Apple ile giriş tamamlanamadı. Tekrar deneyebilirsin."
                case .success(let authorization):
                    guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
                          let data = credential.identityToken,
                          let token = String(data: data, encoding: .utf8),
                          !rawNonce.isEmpty else {
                        model.notice = "Apple kimliği doğrulanamadı."
                        return
                    }
                    let name = AppleGivenName.resolve(credential.fullName, user: credential.user, typed: model.displayName)
                    let nonce = rawNonce
                    rawNonce = ""
                    Task { await model.apple(identityToken: token, rawNonce: nonce, displayName: name) }
                }
            }
            .signInWithAppleButtonStyle(.black)
            .frame(maxWidth: .infinity)
            .frame(height: 48)
            .disabled(model.busy)
            .accessibilityIdentifier("auth.apple")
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
            Text("Yolculuğunun başlangıcını belirleyelim.")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Bebeğinin gelişimini doğru haftada takip edebilmen için bir tarih seç. Haftayı sunucu hesaplar.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            Picker("Tarih türü", selection: $model.dateKind) {
                Text("Son adet").tag("lastPeriod")
                Text("Tahmini doğum").tag("due")
            }
            .pickerStyle(.segmented)
            DatePicker(
                "Gebelik tarihi",
                selection: pregnancyDateBinding,
                in: pregnancyDateRange,
                displayedComponents: .date
            )
            .datePickerStyle(.graphical)
            .environment(\.locale, Locale(identifier: "tr_TR"))
            .accessibilityIdentifier("pregnancy.date")
            .onAppear {
                if model.dateText.isEmpty {
                    model.dateText = pregnancyDateFormatter.string(from: Date())
                }
            }
            PrimaryButton(title: "Tarihi kaydet", enabled: !model.busy) {
                Task { await model.saveDate() }
            }
        }
    }

}
