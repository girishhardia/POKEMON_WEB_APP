import { describe, expect, it } from "vitest";
import { resolveApiBase, resolveWsBase } from "../api";

describe("LAN host-aware API and WebSocket URL resolution", () => {
  it("resolves LAN IPv4 addresses dynamically from browser location", () => {
    expect(resolveApiBase({ protocol: "http:", hostname: "192.168.1.42" })).toBe(
      "http://192.168.1.42:8080"
    );
    expect(resolveWsBase({ protocol: "http:", hostname: "192.168.1.42" })).toBe(
      "ws://192.168.1.42:8080/ws"
    );
    expect(resolveApiBase({ protocol: "http:", hostname: "10.0.0.8" })).toBe(
      "http://10.0.0.8:8080"
    );
  });

  it("uses wss for https origins and falls back to localhost", () => {
    expect(resolveWsBase({ protocol: "https:", hostname: "arena.local" })).toBe(
      "wss://arena.local:8080/ws"
    );
    expect(resolveApiBase(null)).toBe("http://localhost:8080");
    expect(resolveWsBase(null)).toBe("ws://localhost:8080/ws");
  });
});
