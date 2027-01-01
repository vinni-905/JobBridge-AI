import { NextRequest } from "next/server";
import { handleAuthRequest } from "@/lib/server/auth";

export async function POST(request: NextRequest) {
  return handleAuthRequest(request, "register");
}