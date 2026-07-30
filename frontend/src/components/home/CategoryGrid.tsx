import Image from "next/image";
import Link from "next/link";
import type { Category } from "@/types";

export default function CategoryGrid({ categories }: { categories: Category[] }) {
  return (
    <div className="grid grid-cols-2 gap-4 sm:grid-cols-4 lg:grid-cols-8">
      {categories.map((category) => (
        <Link
          key={category.id}
          href={`/products?category=${category.slug}`}
          className="group flex flex-col items-center gap-2 rounded-xl border border-navy-100 p-3 text-center transition-colors hover:border-gold-400 hover:bg-gold-50"
        >
          <div className="relative h-14 w-14 overflow-hidden rounded-full bg-navy-50">
            <Image
              src={category.imageUrl || "https://placehold.co/100x100/0b2545/ffffff.png?text=%20"}
              alt={category.name}
              fill
              sizes="56px"
              className="object-cover"
            />
          </div>
          <span className="text-xs font-medium text-navy-800 group-hover:text-navy-900">
            {category.name}
          </span>
        </Link>
      ))}
    </div>
  );
}
