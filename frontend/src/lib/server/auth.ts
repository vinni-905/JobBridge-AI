import { NextRequest, NextResponse } from "next/server";

import {
  ACCESS_COOKIE,
  backendApiUrl,
  isSameOrigin,
} from "./backend";

type AuthPayload = {
  accessToken?: string;
  tokenType?: string;
  expiresIn?: number;
  user?: {
    id: number;
    email: string;
    role: string;
  };
  message?: string;
};

export async function handleAuthRequest(
  request: NextRequest,
  endpoint: "register" | "login"
): Promise<NextResponse> {

  if (!isSameOrigin(request)) {
    return NextResponse.json(
      { message: "Cross-origin request rejected." },
      { status: 403 }
    );
  }

  try {
    const upstream = await fetch(
      backendApiUrl(`auth/${endpoint}`),
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: await request.text(),
        cache: "no-store",
      }
    );

    const payload = await upstream.json() as AuthPayload;

    if (!upstream.ok) {
      return NextResponse.json(
        payload,
        { status: upstream.status }
      );
    }

    if (
      !payload.accessToken ||
      !payload.user ||
      !payload.expiresIn
    ) {
      return NextResponse.json(
        { message: "Invalid authentication response." },
        { status: 502 }
      );
    }

    // Never expose the JWT to browser JavaScript.
    const response = NextResponse.json({
      user: payload.user,
    });

    response.cookies.set({
      name: ACCESS_COOKIE,
      value: payload.accessToken,
      httpOnly: true,
      secure: process.env.NODE_ENV === "production",
      sameSite: "lax",
      path: "/",
      maxAge: payload.expiresIn,
    });

    return response;

  } catch (error) {
    console.error("Authentication request failed:", error);

    return NextResponse.json(
      { message: "Authentication service is unavailable." },
      { status: 502 }
    );
  }
}