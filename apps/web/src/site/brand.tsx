import Image from 'next/image';
import Link from 'next/link';

export function BrandMark() {
  return (
    <Link className="yb-brand" href="/" aria-label="yonababy">
      <Image
        className="yb-logo"
        src="/site/yonababy_logo.png"
        alt="yonababy"
        width={132}
        height={44}
        priority
      />
    </Link>
  );
}
