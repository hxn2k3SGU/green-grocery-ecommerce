export default function ProductsLoading() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">
      <div className="grid gap-8 lg:grid-cols-[240px_1fr]">
        <div className="hidden lg:block">
          <div className="h-64 animate-pulse rounded-xl bg-navy-50" />
        </div>
        <div>
          <div className="mb-4 h-5 w-32 animate-pulse rounded bg-navy-50" />
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 xl:grid-cols-4">
            {Array.from({ length: 12 }).map((_, i) => (
              <div key={i} className="overflow-hidden rounded-xl border border-navy-100">
                <div className="aspect-square animate-pulse bg-navy-50" />
                <div className="space-y-2 p-3">
                  <div className="h-3 w-1/2 animate-pulse rounded bg-navy-50" />
                  <div className="h-4 w-3/4 animate-pulse rounded bg-navy-50" />
                  <div className="h-4 w-1/3 animate-pulse rounded bg-navy-50" />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
