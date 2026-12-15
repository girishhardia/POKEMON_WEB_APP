import { Client, IMessage } from "@stomp/stompjs";
import { getWsBase } from "@/lib/api";
import { TurnResolutionDTO } from "@/types/battle";

export interface BattleSocketCallbacks {
  onConnectChange: (connected: boolean) => void;
  onResolution: (resolution: TurnResolutionDTO) => void;
  onError: (message: string) => void;
}

export function createBattleStompClient(
  battleId: string,
  callbacks: BattleSocketCallbacks
): Client {
  const client = new Client({
    brokerURL: getWsBase(),
    reconnectDelay: 2500,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      callbacks.onConnectChange(true);
      client.subscribe(`/topic/battle/${battleId}`, (msg: IMessage) => {
        try {
          const payload = JSON.parse(msg.body) as TurnResolutionDTO;
          callbacks.onResolution(payload);
        } catch {
          callbacks.onError("Malformed battle update from server");
        }
      });
      client.subscribe(`/topic/battle/${battleId}/errors`, (msg: IMessage) => {
        try {
          const err = JSON.parse(msg.body) as { message?: string };
          callbacks.onError(err.message ?? "Action rejected");
        } catch {
          callbacks.onError("Action rejected");
        }
      });
    },
    onDisconnect: () => {
      callbacks.onConnectChange(false);
    },
    onWebSocketClose: () => {
      callbacks.onConnectChange(false);
    },
    onStompError: (frame) => {
      callbacks.onError(frame.headers["message"] ?? "WebSocket error");
    },
  });

  return client;
}
