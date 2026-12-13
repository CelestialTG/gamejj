import { NextResponse } from "next/server";
import { getServerStatus } from "@/lib/minecraft-status";

export const dynamic = "force-dynamic";

export async function GET(request: Request) {
  const force = new URL(request.url).searchParams.get("refresh") === "1";
  const status = await getServerStatus(force);
  return NextResponse.json(status, {
    headers: {
      "Cache-Control": "private, max-age=15, stale-while-revalidate=30",
      "X-Content-Type-Options": "nosniff",
    },
  });
}
