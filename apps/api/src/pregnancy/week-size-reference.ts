/**
 * Editorial candidate reference table. Values require clinical/source verification before publishing.
 * 8–19: crown-rump; 20–41: crown-heel. These are educational reference
 * estimates, NOT patient-specific ultrasound results or diagnostic centiles.
 * 0–7 deliberately omitted. Do not extrapolate.
 * Reference URL is provided for manual source verification; do not auto-publish these values.
 */
export const WEEK_SIZE_REFERENCE_URL =
  'https://embryology.med.unsw.edu.au/embryology/index.php?title=Template%3AHuman_fetal_length-weight_table';
export const WEEK_SIZE_REFERENCE_NAME = 'UNSW Embryology – Fetal Development Length & Weight';
export const WEEK_SIZE_REFERENCE_LABEL = 'Haftalık ortalama';

export const WEEK_SIZE_REFERENCE = [
  { week: 8, lengthCm: 1.6, weightGrams: 1, measurementType: 'crown_rump' },
  { week: 9, lengthCm: 2.3, weightGrams: 2, measurementType: 'crown_rump' },
  { week: 10, lengthCm: 3.1, weightGrams: 4, measurementType: 'crown_rump' },
  { week: 11, lengthCm: 4.1, weightGrams: 7, measurementType: 'crown_rump' },
  { week: 12, lengthCm: 5.4, weightGrams: 14, measurementType: 'crown_rump' },
  { week: 13, lengthCm: 7.4, weightGrams: 23, measurementType: 'crown_rump' },
  { week: 14, lengthCm: 8.7, weightGrams: 43, measurementType: 'crown_rump' },
  { week: 15, lengthCm: 10.1, weightGrams: 70, measurementType: 'crown_rump' },
  { week: 16, lengthCm: 11.6, weightGrams: 100, measurementType: 'crown_rump' },
  { week: 17, lengthCm: 13, weightGrams: 140, measurementType: 'crown_rump' },
  { week: 18, lengthCm: 14.2, weightGrams: 190, measurementType: 'crown_rump' },
  { week: 19, lengthCm: 15.3, weightGrams: 240, measurementType: 'crown_rump' },
  { week: 20, lengthCm: 25.6, weightGrams: 300, measurementType: 'crown_heel' },
  { week: 21, lengthCm: 26.7, weightGrams: 360, measurementType: 'crown_heel' },
  { week: 22, lengthCm: 27.8, weightGrams: 430, measurementType: 'crown_heel' },
  { week: 23, lengthCm: 28.9, weightGrams: 501, measurementType: 'crown_heel' },
  { week: 24, lengthCm: 30, weightGrams: 600, measurementType: 'crown_heel' },
  { week: 25, lengthCm: 34.6, weightGrams: 660, measurementType: 'crown_heel' },
  { week: 26, lengthCm: 35.6, weightGrams: 760, measurementType: 'crown_heel' },
  { week: 27, lengthCm: 36.6, weightGrams: 875, measurementType: 'crown_heel' },
  { week: 28, lengthCm: 37.6, weightGrams: 1005, measurementType: 'crown_heel' },
  { week: 29, lengthCm: 38.6, weightGrams: 1153, measurementType: 'crown_heel' },
  { week: 30, lengthCm: 39.9, weightGrams: 1319, measurementType: 'crown_heel' },
  { week: 31, lengthCm: 41.1, weightGrams: 1502, measurementType: 'crown_heel' },
  { week: 32, lengthCm: 42.4, weightGrams: 1702, measurementType: 'crown_heel' },
  { week: 33, lengthCm: 43.7, weightGrams: 1918, measurementType: 'crown_heel' },
  { week: 34, lengthCm: 45, weightGrams: 2146, measurementType: 'crown_heel' },
  { week: 35, lengthCm: 46.2, weightGrams: 2383, measurementType: 'crown_heel' },
  { week: 36, lengthCm: 47.4, weightGrams: 2622, measurementType: 'crown_heel' },
  { week: 37, lengthCm: 48.6, weightGrams: 2859, measurementType: 'crown_heel' },
  { week: 38, lengthCm: 49.8, weightGrams: 3083, measurementType: 'crown_heel' },
  { week: 39, lengthCm: 50.7, weightGrams: 3288, measurementType: 'crown_heel' },
  { week: 40, lengthCm: 51.2, weightGrams: 3462, measurementType: 'crown_heel' },
  { week: 41, lengthCm: 51.7, weightGrams: 3597, measurementType: 'crown_heel' },
] as const;
