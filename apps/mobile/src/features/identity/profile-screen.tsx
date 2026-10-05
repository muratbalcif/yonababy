import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import type { ReactNode } from 'react';
import { router } from 'expo-router';
import { formatCalendarDateTr, parseIsoDate } from '@yonababy/shared';
import { Screen } from '@/components/screen';
import { useAuth } from './auth-context';
import { ActionButton, Field, InlineError } from './auth-ui';
import { colors, radius, spacing, typography } from '@/theme/tokens';

type PreferenceKey = 'growth' | 'spirit' | 'care' | 'journal';

const preferenceItems: Array<{ key: PreferenceKey; icon: string; title: string; description: string }> = [
  { key: 'growth', icon: '🌱', title: 'Bebeğin gelişimi', description: 'Haftalık gelişim ve büyüme içerikleri' },
  { key: 'care', icon: '🤍', title: 'Bakım ve öneriler', description: 'Gebelik sürecine yardımcı günlük içerikler' },
  { key: 'spirit', icon: '✨', title: 'Manevi yolculuk', description: 'Dualar, ayetler ve kısa manevi içerikler' },
  { key: 'journal', icon: '📖', title: 'Anı defteri', description: 'Gebelik yolculuğundaki anılarını kaydet' },
];

export function ProfileScreen() {
  const auth = useAuth();
  const [displayName, setDisplayName] = useState(auth.user?.displayName ?? '');
  const guest = auth.user?.status === 'guest';
  const pregnancy = auth.pregnancy;
  const dueDate = pregnancy ? parseIsoDate(pregnancy.dueDate) : null;
  const week = pregnancy?.week;
  const day = pregnancy?.day;
  const progress = Math.min(100, Math.max(0, ((pregnancy?.totalDays ?? 0) / 280) * 100));

  return (
    <Screen align="start">
      <View style={styles.header}>
        <View style={styles.avatar}><Text style={styles.avatarText}>{initials(displayName)}</Text></View>
        <Text style={styles.eyebrow}>BENİM YOLCULUĞUM</Text>
        <Text style={styles.title}>{displayName.trim() ? `Merhaba, ${displayName.trim()} 🌿` : 'Merhaba 🌿'}</Text>
        <Text style={styles.subtitle}>Gebelik yolculuğundaki bilgilerini ve tercihlerini buradan yönetebilirsin.</Text>
      </View>

      <SectionTitle title="Profilim" />
      <Card>
        <Field label="Görünen ad" onChangeText={setDisplayName} value={displayName} />
        {auth.user?.email ? <InfoRow label="E-posta" value={auth.user.email} /> : null}
        {auth.error ? <InlineError>{auth.error}</InlineError> : null}
        <ActionButton disabled={auth.busy} emphasis="primary" label="Profili kaydet" onPress={() => { void auth.saveProfile(displayName); }} />
      </Card>

      <SectionTitle title="Gebelik yolculuğum" />
      <Card style={styles.pregnancyCard}>
        {pregnancy && week !== null && week !== undefined ? (
          <>
            <View style={styles.pregnancyTop}>
              <View>
                <Text style={styles.cardKicker}>ŞU AN</Text>
                <Text style={styles.weekTitle}>{week}. hafta{day !== null && day !== undefined ? `, ${day}. gün` : ''}</Text>
              </View>
              <Text style={styles.pregnancyIcon}>🤰</Text>
            </View>
            <View style={styles.progressTrack}><View style={[styles.progress, { width: `${progress}%` }]} /></View>
            {dueDate ? <InfoRow label="Tahmini doğum tarihi" value={formatCalendarDateTr(dueDate)} /> : null}
          </>
        ) : (
          <>
            <Text style={styles.cardTitle}>Gebelik bilgilerin</Text>
            <Text style={styles.cardDescription}>Tarihini düzenleyerek haftanı ve tahmini doğum tarihini güncel tut.</Text>
          </>
        )}
        <ActionButton label="Gebelik bilgilerimi düzenle" onPress={() => router.push('/setup')} />
      </Card>

      <SectionTitle title="İçerik tercihlerin" />
      <Card style={styles.preferenceCard}>
        {preferenceItems.map((item, index) => (
          <PreferenceRow key={item.key} icon={item.icon} title={item.title} description={item.description} enabled={auth.preferences[item.key]} last={index === preferenceItems.length - 1} />
        ))}
        <Text style={styles.preferenceNote}>Tercihlerini değiştirmek için gebelik bilgileri akışındaki içerik tercihleri adımını kullanabilirsin.</Text>
      </Card>

      <SectionTitle title="Aile" />
      <Card>
        <View style={styles.featureRow}>
          <View style={styles.featureIcon}><Text>👨‍👩‍👧</Text></View>
          <View style={styles.featureText}>
            <Text style={styles.cardTitle}>Eşini davet et</Text>
            <Text style={styles.cardDescription}>Gebelik yolculuğunu eşinle paylaş.</Text>
          </View>
        </View>
        <ActionButton label="Yakında" disabled onPress={() => undefined} />
      </Card>

      <SectionTitle title="Hesap" />
      <Card>
        {guest ? (
          <ActionButton emphasis="primary" label="Hesap oluştur" onPress={() => router.push('/register')} />
        ) : (
          <ActionButton label="Google hesabını bağla" onPress={() => router.push('/link-account')} />
        )}
        <ActionButton emphasis="danger" label="Hesap silme talebi" onPress={() => router.push('/delete-account')} />
        <ActionButton disabled={auth.busy} label="Çıkış yap" onPress={() => { void auth.signOut().then((done) => { if (done) router.replace('/'); }); }} />
      </Card>

      <View style={styles.footer}>
        <Text style={styles.footerText}>NUR</Text>
        <Text style={styles.footerMeta}>Gebelik yolculuğuna eşlik etmek için.</Text>
      </View>
    </Screen>
  );
}

function SectionTitle({ title }: { title: string }) {
  return <Text style={styles.sectionTitle}>{title}</Text>;
}

function Card({ children, style }: { children: ReactNode; style?: object }) {
  return <View style={[styles.card, style]}>{children}</View>;
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return <View style={styles.infoRow}><Text style={styles.infoLabel}>{label}</Text><Text style={styles.infoValue}>{value}</Text></View>;
}

function PreferenceRow({ icon, title, description, enabled, last }: { icon: string; title: string; description: string; enabled: boolean; last: boolean }) {
  return (
    <View style={[styles.preferenceRow, last ? null : styles.preferenceBorder]}>
      <View style={styles.preferenceIcon}><Text style={styles.preferenceEmoji}>{icon}</Text></View>
      <View style={styles.preferenceCopy}><Text style={styles.preferenceTitle}>{title}</Text><Text style={styles.preferenceDescription}>{description}</Text></View>
      <View style={[styles.statusPill, enabled ? styles.statusOn : styles.statusOff]}><Text style={[styles.statusText, enabled ? styles.statusOnText : styles.statusOffText]}>{enabled ? 'Açık' : 'Kapalı'}</Text></View>
    </View>
  );
}

function initials(value: string) {
  const parts = value.trim().split(/\s+/).filter(Boolean);
  return parts.length ? parts.slice(0, 2).map((part) => part[0]?.toUpperCase() ?? '').join('') : 'N';
}

const styles = StyleSheet.create({
  header: { alignItems: 'center', paddingBottom: spacing.lg, width: '100%' },
  avatar: { alignItems: 'center', backgroundColor: colors.accentWash, borderRadius: 36, height: 72, justifyContent: 'center', marginBottom: spacing.md, width: 72 },
  avatarText: { color: colors.accentInk, fontSize: typography.subtitle, fontWeight: '600' },
  eyebrow: { color: colors.accentInk, fontSize: typography.helper, fontWeight: '600', letterSpacing: 1.2, marginBottom: spacing.xs },
  title: { color: colors.textPrimary, fontSize: typography.title, fontWeight: '600', textAlign: 'center' },
  subtitle: { color: colors.textSecondary, fontSize: typography.body, lineHeight: typography.bodyLine, marginTop: spacing.sm, maxWidth: 330, textAlign: 'center' },
  sectionTitle: { color: colors.textPrimary, fontSize: typography.subtitle, fontWeight: '600', marginBottom: spacing.sm, marginTop: spacing.lg },
  card: { backgroundColor: colors.surface, borderColor: colors.accentWash, borderRadius: radius.lg, borderWidth: 1, padding: spacing.md, width: '100%' },
  pregnancyCard: { backgroundColor: colors.accentWash, borderColor: colors.accentWash },
  preferenceCard: { paddingVertical: spacing.xs },
  pregnancyTop: { alignItems: 'center', flexDirection: 'row', justifyContent: 'space-between' },
  cardKicker: { color: colors.muted, fontSize: typography.helper, fontWeight: '600', letterSpacing: 0.8 },
  weekTitle: { color: colors.textPrimary, fontSize: typography.subtitle, fontWeight: '600', marginTop: spacing.xs },
  pregnancyIcon: { fontSize: 34 },
  progressTrack: { backgroundColor: colors.surface, borderRadius: radius.sm, height: 8, marginTop: spacing.md, overflow: 'hidden', width: '100%' },
  progress: { backgroundColor: colors.accent, borderRadius: radius.sm, height: 8 },
  cardTitle: { color: colors.textPrimary, fontSize: typography.body, fontWeight: '600' },
  cardDescription: { color: colors.textSecondary, fontSize: typography.helper, lineHeight: typography.helperLine, marginTop: spacing.xs },
  infoRow: { alignItems: 'center', flexDirection: 'row', justifyContent: 'space-between', marginTop: spacing.md },
  infoLabel: { color: colors.textSecondary, flex: 1, fontSize: typography.helper },
  infoValue: { color: colors.textPrimary, flexShrink: 1, fontSize: typography.helper, fontWeight: '600', marginLeft: spacing.md, textAlign: 'right' },
  preferenceRow: { alignItems: 'center', flexDirection: 'row', minHeight: 76, paddingHorizontal: spacing.sm, paddingVertical: spacing.sm },
  preferenceBorder: { borderBottomColor: colors.accentWash, borderBottomWidth: 1 },
  preferenceIcon: { alignItems: 'center', backgroundColor: colors.background, borderRadius: radius.md, height: 44, justifyContent: 'center', marginRight: spacing.sm, width: 44 },
  preferenceEmoji: { fontSize: 20 },
  preferenceCopy: { flex: 1 },
  preferenceTitle: { color: colors.textPrimary, fontSize: typography.body, fontWeight: '600' },
  preferenceDescription: { color: colors.textSecondary, fontSize: typography.helper, lineHeight: typography.helperLine, marginTop: 2 },
  statusPill: { borderRadius: 20, marginLeft: spacing.sm, paddingHorizontal: spacing.sm, paddingVertical: spacing.xs },
  statusOn: { backgroundColor: colors.leafSoft },
  statusOff: { backgroundColor: colors.background },
  statusText: { fontSize: typography.helper, fontWeight: '600' },
  statusOnText: { color: colors.success },
  statusOffText: { color: colors.muted },
  preferenceNote: { color: colors.muted, fontSize: typography.helper, lineHeight: typography.helperLine, marginHorizontal: spacing.sm, marginTop: spacing.sm },
  featureRow: { alignItems: 'center', flexDirection: 'row' },
  featureIcon: { alignItems: 'center', backgroundColor: colors.accentWash, borderRadius: radius.md, height: 48, justifyContent: 'center', marginRight: spacing.md, width: 48 },
  featureText: { flex: 1 },
  footer: { alignItems: 'center', paddingBottom: spacing.xxl, paddingTop: spacing.xl, width: '100%' },
  footerText: { color: colors.accentInk, fontSize: typography.body, fontWeight: '600' },
  footerMeta: { color: colors.muted, fontSize: typography.helper, marginTop: spacing.xs },
});
