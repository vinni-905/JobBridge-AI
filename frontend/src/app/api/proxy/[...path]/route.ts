import { NextRequest } from "next/server";

import { proxyBackendApi } from "@/lib/server/backend";

type RouteContext = {
  params: Promise<{
    path: string[];
  }>;
};

async function handleRequest(
  request: NextRequest,
  context: RouteContext
) {
  const { path } = await context.params;

  return proxyBackendApi(request, path);
}

export const GET = handleRequest;
export const POST = handleRequest;
export const PUT = handleRequest;
export const DELETE = handleRequest;