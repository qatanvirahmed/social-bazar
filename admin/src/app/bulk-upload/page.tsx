"use client";

import { useState, ChangeEvent } from "react";
import {
  UploadCloud,
  Download,
  CheckCircle2,
  AlertTriangle,
  Copy,
  Layers,
} from "lucide-react";
import { useAdminStore } from "@/components/AdminStore";
import { StatusBadge } from "@/components/StatusBadge";
import {
  buildBulkPreview,
  chunkArray,
  SAMPLE_CSV_TEMPLATE,
} from "@/lib/csv-utils";
import { CsvImportRow } from "@/lib/types";

export default function BulkUploadPage() {
  const { existingSlugs, importBulkPages } = useAdminStore();
  const [rows, setRows] = useState<CsvImportRow[]>([]);
  const [fileName, setFileName] = useState<string | null>(null);
  const [importing, setImporting] = useState(false);
  const [batchProgress, setBatchProgress] = useState<{
    done: number;
    total: number;
    saved: number;
  } | null>(null);

  const validRows = rows.filter((r) => r.status === "valid");
  const duplicateRows = rows.filter(
    (r) => r.status === "duplicate_db" || r.status === "duplicate_csv"
  );
  const invalidRows = rows.filter((r) => r.status === "invalid");
  const batchChunks = chunkArray(validRows, 400);

  const processCsvText = (text: string, label: string) => {
    setFileName(label);
    setBatchProgress(null);
    const parsed = buildBulkPreview(text, existingSlugs);
    setRows(parsed);
  };

  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const content = typeof reader.result === "string" ? reader.result : "";
      processCsvText(content, file.name);
    };
    reader.readAsText(file);
  };

  const handleDownloadSample = () => {
    const blob = new Blob([SAMPLE_CSV_TEMPLATE], {
      type: "text/csv;charset=utf-8;",
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "social-bazar-pages-sample.csv";
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const handleCommitBatches = async () => {
    if (validRows.length === 0) return;
    setImporting(true);
    setBatchProgress({ done: 0, total: batchChunks.length, saved: 0 });

    let totalSaved = 0;
    for (let i = 0; i < batchChunks.length; i++) {
      // Production: writeBatch(db) commits up to 400 page + page_slugs records per batch.
      await new Promise((resolve) => setTimeout(resolve, 250));
      const chunk = batchChunks[i];
      totalSaved += importBulkPages(chunk);
      setBatchProgress({
        done: i + 1,
        total: batchChunks.length,
        saved: totalSaved,
      });
    }

    setImporting(false);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            CSV Bulk Upload
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Parse CSV in-browser, normalize Facebook URLs, preview duplicate{" "}
            <code className="rounded bg-slate-100 px-1 py-0.5 font-mono text-xs">
              page_slugs
            </code>
            , and commit in 400-item batches.
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => processCsvText(SAMPLE_CSV_TEMPLATE, "sample-preview.csv")}
            className="inline-flex items-center gap-1.5 rounded-lg border border-brand-teal bg-teal-50 px-3.5 py-2 text-xs font-semibold text-brand-teal hover:bg-teal-100"
          >
            <Layers className="h-3.5 w-3.5" />
            <span>Load Sample CSV</span>
          </button>
          <button
            type="button"
            onClick={handleDownloadSample}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Download className="h-3.5 w-3.5" />
            <span>Download Template</span>
          </button>
        </div>
      </div>

      <label className="flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 bg-white px-6 py-10 text-center transition hover:border-brand-orange hover:bg-orange-50/30">
        <UploadCloud className="h-9 w-9 text-brand-orange" />
        <span className="mt-3 text-sm font-semibold text-slate-900">
          {fileName ? `Loaded: ${fileName}` : "Click to upload a CSV file"}
        </span>
        <span className="mt-1 text-xs text-slate-500">
          Required columns: name, facebook_url, category, sub_category, tags
        </span>
        <input
          type="file"
          accept=".csv,text/csv"
          onChange={handleFileChange}
          className="hidden"
        />
      </label>

      {rows.length > 0 ? (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
            <div className="rounded-xl border border-slate-200 bg-white p-4">
              <p className="text-xs font-medium text-slate-500">Parsed Rows</p>
              <p className="mt-1 text-xl font-bold text-slate-900">{rows.length}</p>
            </div>
            <div className="rounded-xl border border-teal-200 bg-teal-50/60 p-4">
              <p className="flex items-center gap-1 text-xs font-medium text-teal-800">
                <CheckCircle2 className="h-3.5 w-3.5" />
                <span>Valid (Ready)</span>
              </p>
              <p className="mt-1 text-xl font-bold text-teal-900">
                {validRows.length}
              </p>
            </div>
            <div className="rounded-xl border border-amber-200 bg-amber-50/70 p-4">
              <p className="flex items-center gap-1 text-xs font-medium text-amber-800">
                <Copy className="h-3.5 w-3.5" />
                <span>Duplicates Skipped</span>
              </p>
              <p className="mt-1 text-xl font-bold text-amber-900">
                {duplicateRows.length}
              </p>
            </div>
            <div className="rounded-xl border border-red-200 bg-red-50/70 p-4">
              <p className="flex items-center gap-1 text-xs font-medium text-red-700">
                <AlertTriangle className="h-3.5 w-3.5" />
                <span>Invalid Rows</span>
              </p>
              <p className="mt-1 text-xl font-bold text-red-900">
                {invalidRows.length}
              </p>
            </div>
          </div>

          <div className="flex flex-col items-start justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:flex-row sm:items-center">
            <div className="text-xs text-slate-600">
              Ready to write{" "}
              <strong className="text-slate-900">{validRows.length}</strong> valid
              entries in{" "}
              <strong className="text-slate-900">{batchChunks.length}</strong>{" "}
              Firestore batch{batchChunks.length === 1 ? "" : "es"} (max 400/batch).
              {batchProgress ? (
                <span className="ml-2 font-semibold text-brand-teal">
                  Saved {batchProgress.saved} items ({batchProgress.done}/
                  {batchProgress.total} batches complete).
                </span>
              ) : null}
            </div>
            <button
              type="button"
              disabled={importing || validRows.length === 0}
              onClick={handleCommitBatches}
              className="rounded-lg bg-brand-orange px-4 py-2 text-xs font-semibold text-white transition hover:bg-brand-orange-dark disabled:opacity-50"
            >
              {importing
                ? "Writing Batches..."
                : `Commit ${validRows.length} Valid Pages`}
            </button>
          </div>

          <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[760px] text-left text-xs">
                <thead className="border-b border-slate-200 bg-slate-50 uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Row</th>
                    <th className="px-4 py-3">Page Name</th>
                    <th className="px-4 py-3">Normalized URL & Slug</th>
                    <th className="px-4 py-3">Category</th>
                    <th className="px-4 py-3">Validation Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {rows.map((row) => (
                    <tr key={`${row.rowNumber}-${row.rawUrl}`} className="hover:bg-slate-50/70">
                      <td className="px-4 py-3 font-mono text-slate-500">
                        #{row.rowNumber}
                      </td>
                      <td className="px-4 py-3 font-semibold text-slate-900">
                        {row.name}
                      </td>
                      <td className="px-4 py-3">
                        <p className="truncate font-mono text-[11px] text-slate-700">
                          {row.normalizedUrl || row.rawUrl}
                        </p>
                        {row.slug ? (
                          <p className="font-mono text-[11px] text-teal-700">
                            slug: {row.slug}
                          </p>
                        ) : null}
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {row.category} → {row.subCategory}
                      </td>
                      <td className="px-4 py-3">
                        {row.status === "valid" ? (
                          <StatusBadge tone="teal">Ready</StatusBadge>
                        ) : row.status === "duplicate_db" ? (
                          <StatusBadge tone="amber">Duplicate (DB)</StatusBadge>
                        ) : row.status === "duplicate_csv" ? (
                          <StatusBadge tone="amber">Duplicate (CSV)</StatusBadge>
                        ) : (
                          <StatusBadge tone="red">Invalid</StatusBadge>
                        )}
                        {row.issue ? (
                          <p className="mt-1 text-[11px] text-slate-500">
                            {row.issue}
                          </p>
                        ) : null}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      ) : null}
    </div>
  );
}
