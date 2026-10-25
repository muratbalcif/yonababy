import { useState, type ReactNode } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { homePregnancyCopy, type ContentPreferences, type PregnancyProfile } from '@yonababy/shared';
import { TabBar } from '@/components/ui/tab-bar';
import { TextLink } from '@/features/identity/auth-ui';
import type { MeResult } from '@/features/identity/auth-api';
import { colors, control, radius, spacing, typography } from '@/theme/tokens';
import { BellGlyph, CareGlyph, ExploreGlyph, HomeGlyph, JournalGlyph, PersonGlyph, SpiritGlyph } from './home-glyphs';
import { HomeMark } from './home-mark';
import { ClosePregnancyPanel } from './close-pregnancy-panel';
import { closePregnancyCopy } from './close-pregnancy';
import { WeekSummary } from './week-summary';

export function HomeScreen({
  user,
  pregnancy,
  preferences,
  onClosePregnancy,
}: {
  user: MeResult;
  pregnancy: PregnancyProfile | null;
  preferences: ContentPreferences;
  onClosePregnancy: () => Promise<void>;
}) {
  const insets = useSafeAreaInsets();
  const [closedNotice, setClosedNotice] = useState<string | null>(null);
  const name = displayName(user);
  const iconColor = colors.textPrimary;
  const dateCopy = homePregnancyCopy(pregnancy);

  return (
    <View style={styles.screen}>
      <ScrollView
        contentContainerStyle={[
          styles.content,
          { paddingTop: insets.top + spacing.lg },
        ]}
      >
        <View style={styles.header}>
          <View style={styles.greeting}>
            <Text style={styles.eyebrow}>Merhaba</Text>
            {name ? (
              <View style={styles.nameRow}>
                <Text style={styles.name}>{name}</Text>
                <View style={styles.nameLeaf} />
              </View>
            ) : null}
            <Text style={styles.lead}>Sen ve minik mucizen bugün de harikasınız.</Text>
            {user.status === 'guest' ? (
              <TextLink
                align="start"
                label="Hesabını oluştur"
                onPress={() => router.push('/register')}
              />
            ) : null}
          </View>
          <View style={styles.tools}>
            <View accessibilityElementsHidden importantForAccessibility="no-hide-descendants" style={styles.tool}>
              <BellGlyph color={iconColor} />
            </View>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="Profil"
              onPress={() => router.push('/profile')}
              style={styles.tool}
            >
              <PersonGlyph color={iconColor} />
            </Pressable>
          </View>
        </View>

        <Pressable
          accessibilityRole="button"
          accessibilityLabel={pregnancy ? 'Gebelik tarihini değiştir' : 'Gebelik tarihi ekle'}
          onPress={() => router.push('/setup')}
          style={styles.week}
        >
          <View style={styles.weekCopy}>
            <Text style={styles.kicker}>{dateCopy.kicker}</Text>
            <Text style={styles.weekTitle}>{dateCopy.title}</Text>
            <Text style={styles.weekNote}>{dateCopy.note}</Text>
          </View>
          <HomeMark />
        </Pressable>

        {pregnancy ? (
          <ClosePregnancyPanel
            onClose={async () => {
              await onClosePregnancy();
              if (user.status !== 'guest') {
                setClosedNotice(closePregnancyCopy.success);
              }
            }}
          />
        ) : null}
        {closedNotice && !pregnancy ? <Text style={styles.weekNote}>{closedNotice}</Text> : null}

        <WeekSummary growthEnabled={preferences.growth} pregnancy={pregnancy} userId={user.id} />

        <View style={styles.grid}>
          <Tile
            title="Günün manevi içeriği"
            body={preferences.spirit ? 'İsteğe bağlı. Hazır olduğunda burada.' : 'Kapalı.'}
            mark={<SpiritGlyph color={colors.leaf} />}
          />
          <Tile
            title="Bu haftanın rehberi"
            body={preferences.growth ? 'Anne ve bebek notu, tarihten sonra.' : 'Kapalı.'}
            mark={<ExploreGlyph color={colors.accentInk} />}
          />
          <Tile
            title="Anı defterim"
            body={preferences.journal ? 'Tercih açık. Bildirim gönderilmez.' : 'Hatırlatma kapalı.'}
            mark={<JournalGlyph color={colors.accentInk} />}
          />
          <Tile
            title="Kendine iyi bak"
            body={preferences.care ? 'Bugünün küçük notu sonra eklenecek.' : 'Kapalı.'}
            mark={<CareGlyph color={colors.accentInk} />}
          />
        </View>

        <View style={styles.banner}>
          <View style={styles.bannerLeaf} />
          <Text style={styles.bannerTitle}>Her adımda birlikte büyüyoruz</Text>
          <Text style={styles.cardBody}>
            Bilimsel takip ve isteğe bağlı manevi içerik yan yana durur.
          </Text>
        </View>
      </ScrollView>
      <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, spacing.sm) }]}>
        <TabBar
          dock
          items={[
            { key: 'home', label: 'Ana Sayfa', active: true, icon: <HomeGlyph color={colors.accentInk} /> },
            { key: 'explore', label: 'Keşfet', disabled: true, icon: <ExploreGlyph color={colors.textSecondary} /> },
            { key: 'journal', label: 'Anı Defteri', disabled: true, icon: <JournalGlyph color={colors.textSecondary} /> },
            { key: 'spirit', label: 'Manevi', disabled: true, icon: <SpiritGlyph color={colors.textSecondary} /> },
            { key: 'profile', label: 'Profil', icon: <PersonGlyph color={colors.textSecondary} /> },
          ]}
          onChange={(key) => {
            if (key === 'profile') {
              router.push('/profile');
            }
          }}
        />
      </View>
    </View>
  );
}

function displayName(user: MeResult) {
  const name = user.displayName?.trim();
  if (name) {
    return name;
  }
  return user.status === 'guest' ? 'Misafir' : null;
}

function Tile({
  title,
  body,
  mark,
}: {
  title: string;
  body: string;
  mark: ReactNode;
}) {
  return (
    <View style={styles.tile}>
      <View style={styles.tileMark}>{mark}</View>
      <Text style={styles.cardTitle}>{title}</Text>
      <Text style={styles.cardBody}>{body}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {
    backgroundColor: colors.background,
    flex: 1,
  },
  content: {
    paddingBottom: spacing.xl,
    paddingHorizontal: spacing.lg,
  },
  header: {
    flexDirection: 'row',
    gap: spacing.md,
  },
  greeting: {
    flex: 1,
  },
  eyebrow: {
    color: colors.textSecondary,
    fontSize: typography.body,
  },
  nameRow: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: spacing.sm,
  },
  name: {
    color: colors.textPrimary,
    flexShrink: 1,
    fontSize: typography.title,
    fontWeight: '600',
    lineHeight: typography.titleLine,
  },
  nameLeaf: {
    backgroundColor: colors.leaf,
    borderRadius: 8,
    height: 18,
    transform: [{ rotate: '-32deg' }],
    width: 10,
  },
  lead: {
    color: colors.textSecondary,
    fontSize: typography.body,
    lineHeight: typography.bodyLine,
    marginTop: spacing.xs,
  },
  tools: {
    flexDirection: 'row',
  },
  tool: {
    alignItems: 'center',
    height: control.minHeight,
    justifyContent: 'center',
    width: control.minHeight,
  },
  week: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: spacing.md,
    marginTop: spacing.lg,
  },
  weekCopy: {
    flex: 1,
  },
  kicker: {
    color: colors.textSecondary,
    fontSize: typography.helper,
  },
  weekTitle: {
    color: colors.textPrimary,
    fontSize: typography.subtitle,
    fontWeight: '600',
    lineHeight: typography.subtitleLine,
    marginTop: spacing.xs,
  },
  weekNote: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.sm,
  },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: spacing.md,
    marginTop: spacing.md,
  },
  tile: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    flexBasis: '47%',
    flexGrow: 1,
    padding: spacing.md,
  },
  tileMark: {
    alignItems: 'center',
    backgroundColor: colors.leafSoft,
    borderRadius: 18,
    height: 36,
    justifyContent: 'center',
    marginBottom: spacing.sm,
    width: 36,
  },
  cardTitle: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
    lineHeight: typography.bodyLine,
  },
  cardBody: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.xs,
  },
  banner: {
    backgroundColor: colors.leafSoft,
    borderRadius: radius.lg,
    marginTop: spacing.md,
    padding: spacing.lg,
  },
  bannerLeaf: {
    backgroundColor: colors.leaf,
    borderRadius: 10,
    height: 28,
    marginBottom: spacing.sm,
    transform: [{ rotate: '-28deg' }],
    width: 14,
  },
  bannerTitle: {
    color: colors.textPrimary,
    fontSize: typography.subtitle,
    fontWeight: '600',
    lineHeight: typography.subtitleLine,
  },
  dock: {
    backgroundColor: colors.surface,
  },
});
