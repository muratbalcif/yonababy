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
                    .accessibilityLabel(L10n.onboardingviewAnneVeBebegi)
            }
            Text(L10n.onboardingviewBirlikteBuyuyenBirYolculuk)
                .font(YonababyFont.badge)
                .tracking(0.8)
                .foregroundStyle(YonababyColor.muted)
            Text(L10n.onboardingviewIcindekiMucizeyleTanismayaHazirMisin)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(L10n.onboardingviewGebelikYolculugunuHaftaHaftaKesfetBebegininGelisiminiTakip)
                .font(YonababyFont.caption)
                .lineSpacing(6)
                .foregroundStyle(YonababyColor.muted)
            PrimaryButton(title: L10n.onboardingviewYolculugaBasla, enabled: !model.busy) { model.step = .intro }
            SecondaryButton(title: L10n.onboardingviewMisafirOlarakDevamEt, enabled: !model.busy) {
                Task { await model.continueAsGuest() }
            }
            QuietLink(title: L10n.onboardingviewGirisYap, enabled: !model.busy) { model.step = .login }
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
                QuietLink(title: L10n.onboardingviewAtla, enabled: !model.busy) {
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
                        Text(L10n.onboardingviewFormattedValue(String(describing: slide + 1), String(describing: slides.count)))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                        PrimaryButton(title: slide == slides.count - 1 ? L10n.onboardingviewBasla : L10n.onboardingviewIleri, enabled: !model.busy) {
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
            }
            HStack {
                Spacer()
                QuietLink(title: L10n.onboardingviewZatenHesabinVarMiGirisYap, enabled: !model.busy) { model.step = .login }
                Spacer()
            }
        }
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
