'use client';

import { useParams } from 'next/navigation';
import { BabyNameForm } from '../form';

export default function EditBabyNamePage() {
  const params = useParams<{ id: string }>();
  return <BabyNameForm id={params.id} />;
}
