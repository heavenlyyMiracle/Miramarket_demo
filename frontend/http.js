export async function send(path, body, access, method, image, headers) {
  const multipart = body instanceof FormData;
  const response = await fetch("/api" + path, {
    method: method || (body ? "POST" : "GET"),
    headers: {
      ...headers,
      ...(body && !multipart && { "Content-Type": "application/json" }),
      ...(access && { Authorization: "Bearer " + access }),
    },
    body: multipart ? body : body && JSON.stringify(body),
  });
  if (!response.ok) {
    const avatarFailed = response.status === 500 &&
      (await response.json().catch(() => null))?.message === "Failed to save avatar";
    throw Object.assign(new Error("HTTP " + response.status), {
      status: response.status, avatarFailed,
    });
  }
  if (image) return response.blob();
  return response.status === 204
    ? null
    : JSON.parse((await response.text()) || "null");
}
