'use client';

import Link from 'next/link';
import { FiArrowRight } from 'react-icons/fi';
import { Button } from '@/components/ui/button';

const Button4 = ({
  label = 'Explore More',
  href,
}: {
  label?: string;
  href?: string;
}) => {
  const content = (
    <>
      {label}
      <FiArrowRight className="size-4 transition-transform duration-200 ease-out group-hover:translate-x-1 group-hover:scale-110" />
    </>
  );

  if (href) {
    return (
      <Button asChild className=" group inline-flex items-center gap-2 rounded-lg">
        <Link href={href}>{content}</Link>
      </Button>
    );
  }

  return (
    <Button className=" group inline-flex items-center gap-2 rounded-lg">
      {content}
    </Button>
  );
};

export default Button4;
