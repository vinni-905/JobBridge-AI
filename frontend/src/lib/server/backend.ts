import { cookies } from "next/headers";
import { NextRequest, NextResponse } from "next/server";

export const ACCESS_COOKIE = "jobbridge_access";

export function backendApiUrl(path: string): string {
  const base = (
    process.env.BACKEND_API_BASE_URL || "http://localhost:8082"
  ).replace(/\/+$/, "");

  return `${base}/api/${path.replace(/^\/+/, "")}`;
}

export function isSameOrigin(request: NextRequest): boolean {
  const origin = request.headers.get("origin");

  if (!origin) return true;

  try {
    return new URL(origin).origin === new URL(request.url).origin;
  } catch {
    return false;
  }
}

export async function getAccessToken(): Promise<string | undefined> {
  const cookieStore = await cookies();
  return cookieStore.get(ACCESS_COOKIE)?.value;
}

function isAllowedApiRequest(path: string, method: string): boolean {
  if (method === "GET" && /^jobs(?:\/\d+)?$/.test(path)) {
    return true;
  }

  if (
    method === "GET" &&
    path === "discovery/greenhouse/boards"
  ) {
    return true;
  }

  if (
    method === "GET" &&
    path === "discovery/greenhouse/registered"
  ) {
    return true;
  }

  if (
    method === "POST" &&
    path === "discovery/greenhouse/registered/import"
  ) {
    return true;
  }

  if (path === "jobs" && method === "POST") {
    return true;
  }

  if (
    method === "PUT" &&
    /^jobs\/\d+\/verify$/.test(path)
  ) {
    return true;
  }

  if (method === "GET" && path === "saved-jobs") {
    return true;
  }

  if (
    ["POST", "DELETE"].includes(method) &&
    /^saved-jobs\/\d+$/.test(path)
  ) {
    return true;
  }

  if (method === "GET" && path === "applications") {
    return true;
  }

  if (
    ["POST", "PUT", "DELETE"].includes(method) &&
    /^applications\/\d+$/.test(path)
  ) {
    return true;
  }

  return false;
}

export async function proxyBackendApi(
  request: NextRequest,
  segments: string[]
): Promise<NextResponse> {
  if (
    !["GET", "POST", "PUT", "DELETE"].includes(request.method)
  ) {
    return NextResponse.json(
      { message: "Method not allowed." },
      { status: 405 }
    );
  }

  if (
    request.method !== "GET" &&
    !isSameOrigin(request)
  ) {
    return NextResponse.json(
      { message: "Cross-origin request rejected." },
      { status: 403 }
    );
  }

  const path = segments.join("/");

  if (!isAllowedApiRequest(path, request.method)) {
    return NextResponse.json(
      { message: "API route not allowed." },
      { status: 404 }
    );
  }

  const token = await getAccessToken();

  const headers = new Headers({
    Accept: "application/json",
  });

  const contentType = request.headers.get("content-type");

  if (contentType) {
    headers.set("Content-Type", contentType);
  }

  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const query = new URL(request.url).search;

  const options: RequestInit = {
    method: request.method,
    headers,
    cache: "no-store",
    redirect: "manual",
  };

  if (request.method !== "GET") {
    options.body = await request.arrayBuffer();
  }

  try {
    const upstream = await fetch(
      `${backendApiUrl(path)}${query}`,
      options
    );

    const responseBody = await upstream.arrayBuffer();

    const responseHeaders = new Headers({
      "Cache-Control": "no-store",
    });

    const responseContentType =
      upstream.headers.get("content-type");

    if (responseContentType) {
      responseHeaders.set("Content-Type", responseContentType);
    }

    return new NextResponse(
      responseBody.byteLength > 0 ? responseBody : null,
      {
        status: upstream.status,
        headers: responseHeaders,
      }
    );
  } catch (error) {
    console.error("Backend proxy request failed:", error);

    return NextResponse.json(
      { message: "Backend service is unavailable." },
      { status: 502 }
    );
  }
}