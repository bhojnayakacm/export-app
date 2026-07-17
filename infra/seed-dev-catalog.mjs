// Dev seed: demo catalog + pending fabricator orgs, via the public API.
// Idempotent: 409s (already exists) are treated as success.
const BASE = "http://localhost:8080";

async function req(path, { method = "GET", token, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: {
      ...(body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  const json = text ? JSON.parse(text) : null;
  return { status: res.status, json };
}

function ok(r, allowConflict = true) {
  if (r.status < 300 || (allowConflict && r.status === 409)) return r;
  throw new Error(`Request failed ${r.status}: ${JSON.stringify(r.json)}`);
}

const login = await req("/api/v1/auth/login", {
  method: "POST",
  body: { email: "admin@exportapp.local", password: "exportapp-admin-dev-1" },
});
if (login.status !== 200) throw new Error("admin login failed: " + login.status);
const token = login.json.accessToken;

const categories = [
  { name: "Quartz", description: "Engineered quartz slabs for countertops and cladding.", coordinatorEmail: "quartz-desk@exportapp.local" },
  { name: "Marble", description: "Natural marble slabs, book-matched lots available.", coordinatorEmail: "marble-desk@exportapp.local" },
  { name: "Granite", description: "High-density granite for heavy-traffic surfaces.", coordinatorEmail: "granite-desk@exportapp.local" },
  { name: "Porcelain Tiles", description: "Large-format porcelain in stone finishes.", coordinatorEmail: "tiles-desk@exportapp.local" },
];
for (const category of categories) {
  ok(await req("/api/v1/admin/catalog/categories", { method: "POST", token, body: category }));
}
const list = ok(await req("/api/v1/admin/catalog/categories", { token }), false).json;
const categoryId = Object.fromEntries(list.map((c) => [c.name, c.id]));

const products = [
  { category: "Quartz", name: "Calacatta Aurea", seed: "calacatta-aurea" },
  { category: "Quartz", name: "Glacier White", seed: "glacier-white" },
  { category: "Quartz", name: "Concrete Ash", seed: "concrete-ash" },
  { category: "Marble", name: "Statuario Venato", seed: "statuario" },
  { category: "Marble", name: "Nero Marquina", seed: "nero-marquina" },
  { category: "Granite", name: "Steel Grey", seed: "steel-grey" },
  { category: "Granite", name: "Black Galaxy", seed: "black-galaxy" },
  { category: "Porcelain Tiles", name: "Travertino Beige", seed: "travertino" },
];
const variantSets = [
  [
    { widthMm: 3200, heightMm: 1600, thicknessMm: 20, finish: "POLISHED", basePriceCents: 45000 },
    { widthMm: 3200, heightMm: 1600, thicknessMm: 20, finish: "MATT", basePriceCents: 42500 },
    { widthMm: 3200, heightMm: 1600, thicknessMm: 30, finish: "POLISHED", basePriceCents: 61000 },
  ],
  [
    { widthMm: 3000, heightMm: 1400, thicknessMm: 20, finish: "POLISHED", basePriceCents: 38000 },
    { widthMm: 3000, heightMm: 1400, thicknessMm: 30, finish: "HONED", basePriceCents: 52000 },
  ],
  [
    { widthMm: 2800, heightMm: 1600, thicknessMm: 20, finish: "LEATHERED", basePriceCents: 47000 },
    { widthMm: 2800, heightMm: 1600, thicknessMm: 30, finish: "FLAMED", basePriceCents: 56500 },
    { widthMm: 2800, heightMm: 1600, thicknessMm: 20, finish: "BRUSHED", basePriceCents: 49500 },
  ],
];
let created = 0;
for (const [index, product] of products.entries()) {
  const res = ok(await req("/api/v1/admin/catalog/products", {
    method: "POST",
    token,
    body: {
      categoryId: categoryId[product.category],
      name: product.name,
      baseImageUrl: `https://picsum.photos/seed/${product.seed}/800/600`,
      isActive: true,
    },
  }));
  if (res.status === 201) {
    created++;
    for (const variant of variantSets[index % variantSets.length]) {
      ok(await req(`/api/v1/admin/catalog/products/${res.json.id}/variants`, {
        method: "POST", token, body: { ...variant, currency: "USD" },
      }));
    }
  }
}

const fabricators = [
  { name: "Coastal Stoneworks LLC", tax: "TAX-COASTAL-001", email: "owner@coastalstoneworks.example", type: "STANDARD_FABRICATOR" },
  { name: "Meridian Surfaces GmbH", tax: "TAX-MERIDIAN-002", email: "admin@meridiansurfaces.example", type: "DELIVERY_PARTNER" },
  { name: "Atlas Countertops Pvt Ltd", tax: "TAX-ATLAS-003", email: "ops@atlascountertops.example", type: "STANDARD_FABRICATOR" },
];
for (const f of fabricators) {
  ok(await req("/api/v1/auth/register-company", {
    method: "POST",
    body: {
      company: { name: f.name, taxNumber: f.tax, licenseNumber: "LIC-" + f.tax, type: f.type },
      admin: { email: f.email, password: "stone-and-steel-7", firstName: "Demo", lastName: "Owner" },
    },
  }));
}

// Approve the demo buyer and one delivery partner so checkout works instantly;
// Atlas stays PENDING so the Approvals tab has work to show.
const queue = ok(await req("/api/v1/admin/organizations?status=PENDING", { token }), false).json;
for (const org of queue) {
  if (["TAX-COASTAL-001", "TAX-MERIDIAN-002"].includes(org.taxNumber)) {
    ok(await req(`/api/v1/admin/organizations/${org.id}/approve`, { method: "POST", token }));
    console.log(`Approved ${org.name}`);
  }
}

console.log(`Seed done. Products created this run: ${created}. Categories: ${list.length}. Demo orgs ensured: ${fabricators.length}.`);
