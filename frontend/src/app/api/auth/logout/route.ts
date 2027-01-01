import { NextRequest, NextResponse } from "next/server";

import {
  ACCESS_COOKIE,
  isSameOrigin,
} from "@/lib/server/backend";

export async function POST(request: NextRequest) {

  if (!isSameOrigin(request)) {
    return NextResponse.json(
      { message: "Cross-origin request rejected." },
      { status: 403 }
    );
  }

  const response = NextResponse.json({
    message: "Logged out successfully.",
  });

  response.cookies.set({
    name: ACCESS_COOKIE,
    value: "",
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "lax",
    path: "/",
    maxAge: 0,
  });

  return response;
}