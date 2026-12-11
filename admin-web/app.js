let sb = null;
let currentUser = null;

const authGate = document.getElementById("auth-gate");
const dashboard = document.getElementById("dashboard");
const authError = document.getElementById("auth-error");

document.getElementById("login-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  authError.classList.add("hidden");
  const url = document.getElementById("sb-url").value.trim();
  const key = document.getElementById("sb-key").value.trim();
  const email = document.getElementById("admin-email").value.trim();
  const password = document.getElementById("admin-password").value;

  try {
    sb = window.supabase.createClient(url, key);
    const { data, error } = await sb.auth.signInWithPassword({ email, password });
    if (error) throw error;
    currentUser = data.user;

    // Server-side verified admin_roles check via Supabase RLS
    const { data: roleRows, error: roleErr } = await sb
      .from("admin_roles")
      .select("role")
      .eq("user_id", currentUser.id);
    if (roleErr) throw roleErr;
    if (!roleRows || roleRows.length === 0) {
      await sb.auth.signOut();
      throw new Error("غير مصرح: هذا الحساب لا يملك صلاحية المشرف في جدول admin_roles.");
    }

    document.getElementById("admin-badge").textContent = `${email} (${roleRows[0].role})`;
    authGate.classList.add("hidden");
    dashboard.classList.remove("hidden");
    await loadAllDashboardData();
  } catch (err) {
    authError.textContent = err.message || "فشل تسجيل الدخول";
    authError.classList.remove("hidden");
  }
});

document.getElementById("logout-btn").addEventListener("click", async () => {
  if (sb) await sb.auth.signOut();
  dashboard.classList.add("hidden");
  authGate.classList.remove("hidden");
});

document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add("active");
  });
});

async function loadAllDashboardData() {
  const [profiles, groups, guides, places, anns, reports, roles] = await Promise.all([
    sb.from("profiles").select("*"),
    sb.from("groups").select("*").order("created_at", { ascending: false }),
    sb.from("guide_items").select("*").order("step_order", { ascending: true }),
    sb.from("places").select("*"),
    sb.from("announcements").select("*").order("created_at", { ascending: false }),
    sb.from("reports").select("*").order("created_at", { ascending: false }),
    sb.from("admin_roles").select("*"),
  ]);

  const openReports = (reports.data || []).filter((r) => r.status === "OPEN").length;
  document.getElementById("stats-grid").innerHTML = [
    ["الحجاج المسجلون", (profiles.data || []).length],
    ["المجموعات", (groups.data || []).length],
    ["دروس المناسك", (guides.data || []).length],
    ["المواقع والمزارات", (places.data || []).length],
    ["بلاغات مفتوحة", openReports],
    ["حالة Supabase", "متصل (RLS نشط)"],
  ].map(([k, v]) => `<div class="stat-card"><div class="muted">${k}</div><div class="stat-value">${v}</div></div>`).join("");

  renderTable("groups-table", ["الاسم", "الرمز", "السكن", "نقطة التجمع"], (groups.data || []).map((g) => [g.name, g.invite_code, g.accommodation_name, g.gathering_name]));
  renderTable("guides-list", ["ID", "الفئة", "عربي", "English"], (guides.data || []).map((g) => [g.id, g.category, g.title_ar, g.title_en]));
  renderTable("places-list", ["ID", "الفئة", "الاسم", "الإحداثيات"], (places.data || []).map((p) => [p.id, p.category, p.name_ar, `${p.latitude}, ${p.longitude}`]));
  renderTable("announcements-list", ["العنوان", "الرسالة", "التاريخ"], (anns.data || []).map((a) => [a.title_ar, a.message_ar, a.created_at]));

  const reportsHtml = (reports.data || []).map((r) => `
    <tr>
      <td>${r.user_email}</td><td>${r.title}</td><td>${r.details}</td><td>${r.status}</td>
      <td>${r.status === "OPEN" ? `<button onclick="resolveReport('${r.id}')">إغلاق</button>` : "تمت المعالجة"}</td>
    </tr>
  `).join("");
  document.getElementById("reports-list").innerHTML = `<table><thead><tr><th>البريد</th><th>العنوان</th><th>التفاصيل</th><th>الحالة</th><th>إجراء</th></tr></thead><tbody>${reportsHtml}</tbody></table>`;

  const roleMap = Object.fromEntries((roles.data || []).map((r) => [r.user_id, r.role]));
  renderTable("users-list", ["UUID", "الاسم", "البريد", "الصلاحية"], (profiles.data || []).map((u) => [u.id, u.full_name, u.email, roleMap[u.id] || "PILGRIM"]));
}

function renderTable(elId, headers, rows) {
  const th = headers.map((h) => `<th>${h}</th>`).join("");
  const tb = rows.map((r) => `<tr>${r.map((c) => `<td>${c ?? ""}</td>`).join("")}</tr>`).join("");
  document.getElementById(elId).innerHTML = `<table><thead><tr>${th}</tr></thead><tbody>${tb}</tbody></table>`;
}

window.resolveReport = async (id) => {
  await sb.from("reports").update({ status: "RESOLVED" }).eq("id", id);
  await loadAllDashboardData();
};

document.getElementById("guide-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    id: document.getElementById("g-id").value.trim(),
    category: document.getElementById("g-cat").value.trim(),
    step_order: parseInt(document.getElementById("g-order").value, 10) || 10,
    title_ar: document.getElementById("g-title-ar").value,
    title_en: document.getElementById("g-title-en").value,
    title_fr: document.getElementById("g-title-fr").value,
    title_ur: document.getElementById("g-title-ur").value,
    summary_ar: document.getElementById("g-sum-ar").value,
    summary_en: document.getElementById("g-sum-en").value,
    summary_fr: document.getElementById("g-sum-en").value,
    summary_ur: document.getElementById("g-sum-ar").value,
    details_ar: document.getElementById("g-det-ar").value,
    details_en: document.getElementById("g-det-en").value,
    details_fr: document.getElementById("g-det-en").value,
    details_ur: document.getElementById("g-det-ar").value,
    dua_arabic: document.getElementById("g-dua").value,
  };
  await sb.from("guide_items").upsert(payload);
  e.target.reset();
  await loadAllDashboardData();
});

document.getElementById("place-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    id: document.getElementById("p-id").value.trim(),
    category: document.getElementById("p-cat").value.trim(),
    city: document.getElementById("p-city").value.trim(),
    name_ar: document.getElementById("p-name-ar").value,
    name_en: document.getElementById("p-name-en").value,
    name_fr: document.getElementById("p-name-en").value,
    name_ur: document.getElementById("p-name-ar").value,
    description_ar: document.getElementById("p-desc-ar").value,
    description_en: document.getElementById("p-desc-en").value,
    description_fr: document.getElementById("p-desc-en").value,
    description_ur: document.getElementById("p-desc-ar").value,
    latitude: parseFloat(document.getElementById("p-lat").value),
    longitude: parseFloat(document.getElementById("p-lng").value),
    is_mazar: document.getElementById("p-mazar").checked,
  };
  await sb.from("places").upsert(payload);
  e.target.reset();
  await loadAllDashboardData();
});

document.getElementById("ann-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  await sb.from("announcements").insert({
    title_ar: document.getElementById("a-title-ar").value,
    title_en: document.getElementById("a-title-en").value,
    message_ar: document.getElementById("a-msg-ar").value,
    message_en: document.getElementById("a-msg-en").value,
    created_by: currentUser.id,
  });
  e.target.reset();
  await loadAllDashboardData();
});

document.getElementById("role-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  await sb.from("admin_roles").upsert({
    user_id: document.getElementById("r-uid").value.trim(),
    role: document.getElementById("r-role").value,
  });
  e.target.reset();
  await loadAllDashboardData();
});
