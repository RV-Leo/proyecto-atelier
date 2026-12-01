const supabaseUrl = process.env.SUPABASE_URL?.replace(/\/$/, "");
const serviceKey = process.env.SUPABASE_SERVICE_ROLE_KEY;
const targetEmail = (process.env.SUPABASE_ADMIN_EMAIL ?? "admin1@admin.com").trim().toLowerCase();

if (!supabaseUrl || !serviceKey) {
  throw new Error("Define SUPABASE_URL y SUPABASE_SERVICE_ROLE_KEY en esta sesión de PowerShell.");
}

const headers = {
  apikey: serviceKey,
  Authorization: `Bearer ${serviceKey}`,
  "Content-Type": "application/json",
};

let page = 1;
let targetUser = null;
while (!targetUser) {
  const response = await fetch(`${supabaseUrl}/auth/v1/admin/users?page=${page}&per_page=1000`, { headers });
  if (!response.ok) {
    throw new Error(`Supabase no pudo listar usuarios (${response.status}): ${await response.text()}`);
  }
  const result = await response.json();
  const users = result.users ?? [];
  targetUser = users.find((user) => user.email?.toLowerCase() === targetEmail);
  if (targetUser || users.length < 1000) break;
  page += 1;
}

if (!targetUser) {
  throw new Error(`No existe ${targetEmail} en Supabase Auth. Regístralo primero en la app o en el Dashboard.`);
}

const existingMetadata = targetUser.app_metadata ?? {};
const response = await fetch(`${supabaseUrl}/auth/v1/admin/users/${targetUser.id}`, {
  method: "PUT",
  headers,
  body: JSON.stringify({ app_metadata: { ...existingMetadata, role: "admin" } }),
});

if (!response.ok) {
  throw new Error(`Supabase no pudo asignar el rol (${response.status}): ${await response.text()}`);
}

console.log(`Rol admin asignado a ${targetEmail}. Cierra sesión y vuelve a entrar en la app.`);
