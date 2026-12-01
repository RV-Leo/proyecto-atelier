import { applicationDefault, initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";

initializeApp({ credential: applicationDefault() });

const email = "admin1@admin.com";
const auth = getAuth();
const user = await auth.getUserByEmail(email);

if (!user.emailVerified) {
  throw new Error(`Verifica primero el correo ${email} en Firebase Authentication.`);
}

await auth.setCustomUserClaims(user.uid, {
  ...user.customClaims,
  role: "authenticated",
  admin: true,
});

console.log(`Claims role=authenticated y admin=true asignados a ${email}.`);
