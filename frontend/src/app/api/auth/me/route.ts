import { NextResponse } from "next/server";

import {
  ACCESS_COOKIE,
  backendApiUrl,
  getAccessToken,
} from "@/lib/server/backend";

export async function GET() {
  const token = await getAccessToken();

  if (!token) {
    return NextResponse.json(
      { message: "Not authenticated." },
      { status: 401 }
    );
  }

  try {
    const upstream = await fetch(
      backendApiUrl("auth/me"),
      {
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: "application/json",
        },
        cache: "no-store",
      }
    );

    const payload = await upstream.json().catch(() => ({
      message: "Unable to verify session.",
    }));

    const response = NextResponse.json(
      payload,
      { status: upstream.status }
    );

    if (upstream.status === 401) {
      response.cookies.set({
        name: ACCESS_COOKIE,
        value: "",
        httpOnly: true,
        secure: process.env.NODE_ENV === "production",
        sameSite: "lax",
        path: "/",
        maxAge: 0,
      });
    }

    return response;

  } catch (error) {
    console.error("Session verification failed:", error);

    return NextResponse.json(
      { message: "Authentication service is unavailable." },
      { status: 502 }
    );
  }
}