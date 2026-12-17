"use client";

import { useMemo, useState, FormEvent } from "react";
import {
  Plus,
  Pencil,
  Trash2,
  Search,
  FolderTree,
  Store,
  Tag,
  X,
  ExternalLink,
} from "lucide-react";
import { useAdminStore } from "@/components/AdminStore";
import { StatusBadge } from "@/components/StatusBadge";
import { PageRecord } from "@/lib/types";
import { normalizeFacebookUrl } from "@/lib/url-utils";

export default function PagesAndCategoriesPage() {
  const {
    categories,
    pages,
    addCategory,
    addSubCategory,
    addTag,
    removeTag,
    upsertPage,
    deletePage,
    togglePageFlag,
  } = useAdminStore();

  const [activeTab, setActiveTab] = useState<"pages" | "taxonomy">("pages");
  const [searchQuery, setSearchQuery] = useState("");
  const [categoryFilter, setCategoryFilter] = useState("all");

  // Page Modal state
  const [modalOpen, setModalOpen] = useState(false);
  const [editingPage, setEditingPage] = useState<PageRecord | null>(null);
  const [formName, setFormName] = useState("");
  const [formUrl, setFormUrl] = useState("");
  const [formCategory, setFormCategory] = useState(categories[0]?.name ?? "Fashion");
  const [formSubCategory, setFormSubCategory] = useState(
    categories[0]?.subCategories[0]?.name ?? "General"
  );
  const [formTags, setFormTags] = useState("");
  const [formSponsored, setFormSponsored] = useState(false);
  const [formEmerging, setFormEmerging] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  // Taxonomy form state
  const [newCategoryName, setNewCategoryName] = useState("");
  const [newSubNames, setNewSubNames] = useState<Record<string, string>>({});
  const [newTagInputs, setNewTagInputs] = useState<Record<string, string>>({});

  const filteredPages = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return pages.filter((p) => {
      const matchesCat = categoryFilter === "all" || p.categoryName === categoryFilter;
      const matchesQ =
        !q ||
        p.name.toLowerCase().includes(q) ||
        p.slug.toLowerCase().includes(q) ||
        p.tags.some((t) => t.toLowerCase().includes(q));
      return matchesCat && matchesQ;
    });
  }, [pages, searchQuery, categoryFilter]);

  const openCreateModal = () => {
    setEditingPage(null);
    setFormName("");
    setFormUrl("");
    setFormCategory(categories[0]?.name ?? "Fashion");
    setFormSubCategory(categories[0]?.subCategories[0]?.name ?? "General");
    setFormTags("");
    setFormSponsored(false);
    setFormEmerging(false);
    setFormError(null);
    setModalOpen(true);
  };

  const openEditModal = (page: PageRecord) => {
    setEditingPage(page);
    setFormName(page.name);
    setFormUrl(page.normalizedUrl);
    setFormCategory(page.categoryName);
    setFormSubCategory(page.subCategoryName);
    setFormTags(page.tags.join(", "));
    setFormSponsored(page.isSponsored);
    setFormEmerging(page.isNewEmerging);
    setFormError(null);
    setModalOpen(true);
  };

  const handleSavePage = (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    const normalized = normalizeFacebookUrl(formUrl);
    if (!normalized.valid) {
      setFormError(normalized.error ?? "Invalid Facebook URL");
      return;
    }

    const record: PageRecord = {
      id: editingPage?.id ?? `pg_${Date.now()}`,
      name: formName.trim(),
      facebookUrl: formUrl.trim(),
      normalizedUrl: normalized.normalizedUrl,
      slug: normalized.slug,
      categoryId: editingPage?.categoryId ?? "cat_custom",
      categoryName: formCategory,
      subCategoryId: editingPage?.subCategoryId ?? "sub_custom",
      subCategoryName: formSubCategory,
      tags: formTags
        .split(",")
        .map((t) => t.trim().toLowerCase())
        .filter(Boolean),
      weightedRating: editingPage?.weightedRating ?? 0,
      verifiedReviewCount: editingPage?.verifiedReviewCount ?? 0,
      unconfirmedReviewCount: editingPage?.unconfirmedReviewCount ?? 0,
      isSponsored: formSponsored,
      isNewEmerging: formEmerging,
      status: editingPage?.status ?? "active",
      createdAt: editingPage?.createdAt ?? new Date().toISOString().slice(0, 10),
      createdByLabel: editingPage?.createdByLabel ?? "Admin",
    };

    upsertPage(record);
    setModalOpen(false);
  };

  const handleAddCategory = (e: FormEvent) => {
    e.preventDefault();
    if (!newCategoryName.trim()) return;
    addCategory(newCategoryName);
    setNewCategoryName("");
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Pages & Micro-Categories
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Curate pages with Sponsored / New Emerging flags and manage the Category → Sub-category → Tags tree.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <div className="inline-flex rounded-lg border border-slate-200 bg-white p-1">
            <button
              type="button"
              onClick={() => setActiveTab("pages")}
              className={`inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                activeTab === "pages"
                  ? "bg-brand-orange text-white"
                  : "text-slate-600 hover:text-slate-900"
              }`}
            >
              <Store className="h-3.5 w-3.5" />
              <span>Pages ({pages.length})</span>
            </button>
            <button
              type="button"
              onClick={() => setActiveTab("taxonomy")}
              className={`inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                activeTab === "taxonomy"
                  ? "bg-brand-teal text-white"
                  : "text-slate-600 hover:text-slate-900"
              }`}
            >
              <FolderTree className="h-3.5 w-3.5" />
              <span>Taxonomy ({categories.length})</span>
            </button>
          </div>

          {activeTab === "pages" ? (
            <button
              type="button"
              onClick={openCreateModal}
              className="inline-flex items-center gap-1.5 rounded-lg bg-brand-orange px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-orange-dark"
            >
              <Plus className="h-4 w-4" />
              <span>Add Page</span>
            </button>
          ) : null}
        </div>
      </div>

      {activeTab === "pages" ? (
        <div className="rounded-xl border border-slate-200 bg-white shadow-sm">
          <div className="flex flex-col gap-3 border-b border-slate-200 p-4 sm:flex-row sm:items-center sm:justify-between">
            <div className="relative flex-1 sm:max-w-sm">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search by name, slug, or tag..."
                className="w-full rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-sm outline-none focus:border-brand-orange focus:ring-2 focus:ring-orange-100"
              />
            </div>
            <select
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 outline-none focus:border-brand-teal"
            >
              <option value="all">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.name}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[780px] text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3">Page & Slug</th>
                  <th className="px-4 py-3">Category / Tags</th>
                  <th className="px-4 py-3">Weighted Score</th>
                  <th className="px-4 py-3 text-center">Sponsored</th>
                  <th className="px-4 py-3 text-center">New Emerging</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredPages.map((page) => (
                  <tr key={page.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3.5">
                      <div className="flex items-center gap-1.5">
                        <span className="font-semibold text-slate-900">
                          {page.name}
                        </span>
                        <a
                          href={page.normalizedUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="text-slate-400 hover:text-brand-teal"
                          aria-label={`Open ${page.name}`}
                        >
                          <ExternalLink className="h-3.5 w-3.5" />
                        </a>
                      </div>
                      <p className="mt-0.5 font-mono text-xs text-slate-500">
                        slug: {page.slug}
                      </p>
                    </td>
                    <td className="px-4 py-3.5">
                      <p className="text-xs font-medium text-slate-800">
                        {page.categoryName} → {page.subCategoryName}
                      </p>
                      <div className="mt-1 flex flex-wrap gap-1">
                        {page.tags.map((tag) => (
                          <span
                            key={tag}
                            className="rounded bg-slate-100 px-1.5 py-0.5 text-[11px] text-slate-600"
                          >
                            #{tag}
                          </span>
                        ))}
                      </div>
                    </td>
                    <td className="px-4 py-3.5">
                      <StatusBadge tone="teal">
                        {page.weightedRating > 0
                          ? page.weightedRating.toFixed(2)
                          : "Unrated"}
                      </StatusBadge>
                      <p className="mt-1 text-[11px] text-slate-500">
                        {page.verifiedReviewCount} verified · {page.unconfirmedReviewCount} unconf.
                      </p>
                    </td>
                    <td className="px-4 py-3.5 text-center">
                      <input
                        type="checkbox"
                        checked={page.isSponsored}
                        onChange={() => togglePageFlag(page.id, "isSponsored")}
                        className="h-4 w-4 rounded border-slate-300 text-brand-orange focus:ring-brand-orange"
                        aria-label={`Mark ${page.name} as Sponsored`}
                      />
                    </td>
                    <td className="px-4 py-3.5 text-center">
                      <input
                        type="checkbox"
                        checked={page.isNewEmerging}
                        onChange={() => togglePageFlag(page.id, "isNewEmerging")}
                        className="h-4 w-4 rounded border-slate-300 text-brand-teal focus:ring-brand-teal"
                        aria-label={`Mark ${page.name} as New Emerging`}
                      />
                    </td>
                    <td className="px-4 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => openEditModal(page)}
                          className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900"
                          aria-label={`Edit ${page.name}`}
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => deletePage(page.id)}
                          className="rounded-md p-1.5 text-slate-500 hover:bg-red-50 hover:text-red-600"
                          aria-label={`Delete ${page.name}`}
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="space-y-4">
          <form
            onSubmit={handleAddCategory}
            className="flex flex-col gap-2 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row"
          >
            <input
              type="text"
              value={newCategoryName}
              onChange={(e) => setNewCategoryName(e.target.value)}
              placeholder="New top-level category (e.g., Home Decor)"
              className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-brand-teal"
            />
            <button
              type="submit"
              className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-brand-teal px-4 py-2 text-xs font-semibold text-white transition hover:bg-brand-teal-dark"
            >
              <Plus className="h-4 w-4" />
              <span>Add Category</span>
            </button>
          </form>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            {categories.map((cat) => (
              <div
                key={cat.id}
                className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex items-center justify-between border-b border-slate-100 pb-3">
                  <div>
                    <h2 className="text-base font-bold text-slate-900">
                      {cat.name}
                    </h2>
                    <p className="font-mono text-xs text-slate-400">
                      /{cat.slug}
                    </p>
                  </div>
                  <StatusBadge tone="orange">
                    {cat.subCategories.length} sub-categories
                  </StatusBadge>
                </div>

                <div className="mt-4 space-y-3">
                  {cat.subCategories.map((sub) => (
                    <div
                      key={sub.id}
                      className="rounded-lg border border-slate-100 bg-slate-50 p-3"
                    >
                      <p className="text-sm font-semibold text-slate-800">
                        {sub.name}
                      </p>
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {sub.tags.map((tag) => (
                          <span
                            key={tag}
                            className="inline-flex items-center gap-1 rounded-full border border-teal-200 bg-white px-2.5 py-0.5 text-xs text-teal-800"
                          >
                            <Tag className="h-3 w-3" />
                            {tag}
                            <button
                              type="button"
                              onClick={() => removeTag(cat.id, sub.id, tag)}
                              className="ml-0.5 text-slate-400 hover:text-red-600"
                              aria-label={`Remove tag ${tag}`}
                            >
                              <X className="h-3 w-3" />
                            </button>
                          </span>
                        ))}
                      </div>
                      <div className="mt-2.5 flex gap-2">
                        <input
                          type="text"
                          value={newTagInputs[sub.id] ?? ""}
                          onChange={(e) =>
                            setNewTagInputs((prev) => ({
                              ...prev,
                              [sub.id]: e.target.value,
                            }))
                          }
                          placeholder="Add micro-tag..."
                          className="flex-1 rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs outline-none focus:border-brand-teal"
                        />
                        <button
                          type="button"
                          onClick={() => {
                            const val = newTagInputs[sub.id] ?? "";
                            addTag(cat.id, sub.id, val);
                            setNewTagInputs((prev) => ({ ...prev, [sub.id]: "" }));
                          }}
                          className="rounded-md bg-slate-800 px-2.5 py-1 text-xs font-medium text-white hover:bg-slate-900"
                        >
                          Add
                        </button>
                      </div>
                    </div>
                  ))}

                  <div className="flex gap-2 pt-1">
                    <input
                      type="text"
                      value={newSubNames[cat.id] ?? ""}
                      onChange={(e) =>
                        setNewSubNames((prev) => ({
                          ...prev,
                          [cat.id]: e.target.value,
                        }))
                      }
                      placeholder="New sub-category name..."
                      className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs outline-none focus:border-brand-orange"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        const val = newSubNames[cat.id] ?? "";
                        addSubCategory(cat.id, val);
                        setNewSubNames((prev) => ({ ...prev, [cat.id]: "" }));
                      }}
                      className="rounded-lg bg-brand-orange px-3 py-1.5 text-xs font-semibold text-white hover:bg-brand-orange-dark"
                    >
                      Add Sub
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {modalOpen ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                {editingPage ? "Edit Page" : "Add New F-Commerce Page"}
              </h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSavePage} className="mt-4 space-y-4">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Page Name
                </label>
                <input
                  type="text"
                  required
                  value={formName}
                  onChange={(e) => setFormName(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-brand-orange"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Facebook URL
                </label>
                <input
                  type="text"
                  required
                  value={formUrl}
                  onChange={(e) => setFormUrl(e.target.value)}
                  placeholder="https://www.facebook.com/pagename"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-brand-orange"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Category
                  </label>
                  <select
                    value={formCategory}
                    onChange={(e) => setFormCategory(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.name}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-700">
                    Sub-Category
                  </label>
                  <input
                    type="text"
                    value={formSubCategory}
                    onChange={(e) => setFormSubCategory(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-700">
                  Tags (comma-separated)
                </label>
                <input
                  type="text"
                  value={formTags}
                  onChange={(e) => setFormTags(e.target.value)}
                  placeholder="saree, jamdani, cod"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <div className="flex items-center gap-6 pt-1">
                <label className="flex items-center gap-2 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={formSponsored}
                    onChange={(e) => setFormSponsored(e.target.checked)}
                    className="h-4 w-4 rounded border-slate-300 text-brand-orange"
                  />
                  <span>Sponsored</span>
                </label>
                <label className="flex items-center gap-2 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={formEmerging}
                    onChange={(e) => setFormEmerging(e.target.checked)}
                    className="h-4 w-4 rounded border-slate-300 text-brand-teal"
                  />
                  <span>New Emerging</span>
                </label>
              </div>

              {formError ? (
                <p className="rounded-lg bg-red-50 px-3 py-2 text-xs text-red-700">
                  {formError}
                </p>
              ) : null}

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-lg bg-brand-orange px-4 py-2 text-xs font-semibold text-white hover:bg-brand-orange-dark"
                >
                  Save Page
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}
    </div>
  );
}
