import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { buildUrl, type SearchParams } from "@/lib/queryString";
import { cn } from "@/lib/utils";

interface Props {
  page: number;
  totalPages: number;
  searchParams: SearchParams;
}

export default function Pagination({ page, totalPages, searchParams }: Props) {
  if (totalPages <= 1) return null;

  const pages = Array.from({ length: totalPages }, (_, i) => i).filter(
    (p) => p === 0 || p === totalPages - 1 || Math.abs(p - page) <= 1
  );

  return (
    <nav className="mt-8 flex items-center justify-center gap-1">
      <PageLink
        page={page - 1}
        disabled={page === 0}
        searchParams={searchParams}
        label={<ChevronLeft className="h-4 w-4" />}
      />

      {pages.map((p, idx) => (
        <span key={p} className="flex items-center gap-1">
          {idx > 0 && pages[idx - 1] !== p - 1 && <span className="px-1 text-navy-400">...</span>}
          <PageLink page={p} active={p === page} searchParams={searchParams} label={p + 1} />
        </span>
      ))}

      <PageLink
        page={page + 1}
        disabled={page === totalPages - 1}
        searchParams={searchParams}
        label={<ChevronRight className="h-4 w-4" />}
      />
    </nav>
  );
}

function PageLink({
  page,
  active,
  disabled,
  searchParams,
  label,
}: {
  page: number;
  active?: boolean;
  disabled?: boolean;
  searchParams: SearchParams;
  label: React.ReactNode;
}) {
  if (disabled) {
    return (
      <span className="flex h-9 w-9 items-center justify-center rounded-md text-navy-300">{label}</span>
    );
  }

  return (
    <Link
      href={buildUrl("/products", searchParams, { page: page === 0 ? undefined : page })}
      className={cn(
        "flex h-9 w-9 items-center justify-center rounded-md text-sm font-medium",
        active ? "bg-navy-900 text-white" : "text-navy-700 hover:bg-navy-50"
      )}
    >
      {label}
    </Link>
  );
}
