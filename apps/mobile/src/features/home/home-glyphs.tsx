import { StyleSheet, View } from 'react-native';

export function HomeGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.roof, { borderBottomColor: color }]} />
      <View style={[styles.house, { backgroundColor: color }]} />
    </View>
  );
}

export function ExploreGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.ring, { borderColor: color }]} />
    </View>
  );
}

export function JournalGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.page, { borderColor: color }]}>
        <View style={[styles.line, { backgroundColor: color }]} />
        <View style={[styles.line, { backgroundColor: color }]} />
      </View>
    </View>
  );
}

export function SpiritGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.leaf, { backgroundColor: color }]} />
    </View>
  );
}

export function PersonGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.head, { backgroundColor: color }]} />
      <View style={[styles.shoulders, { backgroundColor: color }]} />
    </View>
  );
}

export function CareGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={styles.heartRow}>
        <View style={[styles.heart, { backgroundColor: color }]} />
        <View style={[styles.heartRight, { backgroundColor: color }]} />
      </View>
    </View>
  );
}

export function BellGlyph({ color }: { color: string }) {
  return (
    <View style={styles.box}>
      <View style={[styles.bell, { borderColor: color }]} />
      <View style={[styles.clapper, { backgroundColor: color }]} />
    </View>
  );
}

const styles = StyleSheet.create({
  box: {
    alignItems: 'center',
    height: 24,
    justifyContent: 'center',
    width: 24,
  },
  roof: {
    borderBottomWidth: 7,
    borderLeftColor: 'transparent',
    borderLeftWidth: 8,
    borderRightColor: 'transparent',
    borderRightWidth: 8,
    height: 0,
    width: 0,
  },
  house: {
    borderRadius: 2,
    height: 9,
    marginTop: 1,
    width: 12,
  },
  ring: {
    borderRadius: 8,
    borderWidth: 2,
    height: 16,
    width: 16,
  },
  page: {
    borderRadius: 3,
    borderWidth: 2,
    height: 16,
    justifyContent: 'center',
    paddingHorizontal: 2,
    width: 14,
  },
  line: {
    height: 2,
    marginVertical: 1,
    width: '100%',
  },
  leaf: {
    borderRadius: 8,
    height: 16,
    transform: [{ rotate: '-36deg' }],
    width: 8,
  },
  heartRow: {
    alignItems: 'center',
    flexDirection: 'row',
  },
  heart: {
    borderRadius: 6,
    height: 10,
    transform: [{ rotate: '-40deg' }],
    width: 10,
  },
  heartRight: {
    borderRadius: 6,
    height: 10,
    marginLeft: -4,
    transform: [{ rotate: '40deg' }],
    width: 10,
  },
  head: {
    borderRadius: 5,
    height: 8,
    width: 8,
  },
  shoulders: {
    borderTopLeftRadius: 8,
    borderTopRightRadius: 8,
    height: 7,
    marginTop: 2,
    width: 14,
  },
  bell: {
    borderRadius: 6,
    borderWidth: 2,
    height: 12,
    width: 12,
  },
  clapper: {
    borderRadius: 2,
    height: 3,
    marginTop: 1,
    width: 3,
  },
});
