import { LucideIcon } from "lucide-react";

export function StatsCard({
  label,
  value,
  sublabel,
  icon: Icon,
  accent = "orange",
}: {
  label: string;
  value: string | number;
  sublabel?: string;
  icon: LucideIcon;
  accent?: "orange" | "teal";
}) {
  const iconBox =
    accent === "teal"
      ? "bg-teal-50 text-brand-teal border-teal-100"
      : "bg-orange-50 text-brand-orange border-orange-100";

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition hover:shadow-md">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-slate-500">
            {label}
          </p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
            {value}
          </p>
          {sublabel ? (
            <p className="mt-1 text-xs text-slate-500">{sublabel}</p>
          ) : null}
        </div>
        <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg border ${iconBox}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
    </div>
  );
}
