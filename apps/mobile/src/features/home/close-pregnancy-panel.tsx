import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { ActionButton, TextLink } from '@/features/identity/auth-ui';
import { AuthRequestError } from '@/features/identity/auth-api';
import { colors, radius, spacing, typography } from '@/theme/tokens';
import { closeFailureMessage, closePregnancyCopy, shouldSendClose } from './close-pregnancy';

export function ClosePregnancyPanel({ onClose }: { onClose: () => Promise<void> }) {
  const [confirming, setConfirming] = useState(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function confirm() {
    if (!shouldSendClose({ confirmed: confirming, pending })) {
      return;
    }
    setPending(true);
    setError(null);
    try {
      await onClose();
    } catch (caught) {
      const status = caught instanceof AuthRequestError ? caught.status : 500;
      const message = caught instanceof Error ? caught.message : 'Gebelik kapatılamadı.';
      setError(closeFailureMessage(status, message));
      setPending(false);
    }
  }

  if (!confirming) {
    return (
      <TextLink align="start" label={closePregnancyCopy.open} onPress={() => setConfirming(true)} />
    );
  }

  return (
    <View style={styles.panel}>
      <Text style={styles.title}>{closePregnancyCopy.title}</Text>
      <Text style={styles.body}>{closePregnancyCopy.body}</Text>
      {error ? <Text style={styles.error}>{error}</Text> : null}
      <ActionButton
        busy={pending}
        disabled={pending}
        emphasis="danger"
        label={pending ? closePregnancyCopy.pending : closePregnancyCopy.confirm}
        onPress={() => void confirm()}
      />
      <ActionButton
        disabled={pending}
        label={closePregnancyCopy.cancel}
        onPress={() => {
          setConfirming(false);
          setError(null);
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  panel: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    marginTop: spacing.md,
    padding: spacing.md,
  },
  title: {
    color: colors.textPrimary,
    fontSize: typography.body,
    fontWeight: '600',
  },
  body: {
    color: colors.textSecondary,
    fontSize: typography.helper,
    lineHeight: typography.helperLine,
    marginTop: spacing.xs,
  },
  error: {
    color: colors.error,
    fontSize: typography.helper,
    marginTop: spacing.sm,
  },
});
