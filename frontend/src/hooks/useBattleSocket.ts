"use client";

import { Client } from "@stomp/stompjs";
import { useCallback, useEffect, useRef, useState } from "react";
import { createBattleStompClient } from "@/lib/stompClient";
import {
  ActionInputDTO,
  ForcedSwitchInputDTO,
  TurnResolutionDTO,
} from "@/types/battle";

export function useBattleSocket(
  battleId: string,
  playerToken: string | null,
  onResolution: (resolution: TurnResolutionDTO) => void,
  onError: (msg: string) => void
) {
  const [connected, setConnected] = useState(false);
  const clientRef = useRef<Client | null>(null);
  const onResolutionRef = useRef(onResolution);
  const onErrorRef = useRef(onError);

  useEffect(() => {
    onResolutionRef.current = onResolution;
  }, [onResolution]);

  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  useEffect(() => {
    if (!battleId) return;

    const client = createBattleStompClient(battleId, {
      onConnectChange: setConnected,
      onResolution: (res) => onResolutionRef.current(res),
      onError: (msg) => onErrorRef.current(msg),
    });

    client.activate();
    clientRef.current = client;

    return () => {
      clientRef.current = null;
      void client.deactivate();
    };
  }, [battleId]);

  const sendPayloadViaSocket = useCallback(
    (payload: {
      moveIndex?: number;
      actions?: ActionInputDTO[];
      forcedSwitches?: ForcedSwitchInputDTO[];
    }): boolean => {
      const client = clientRef.current;
      if (!client || !client.connected || !playerToken) {
        return false;
      }
      client.publish({
        destination: `/app/battle/${battleId}/action`,
        body: JSON.stringify({ playerToken, ...payload }),
      });
      return true;
    },
    [battleId, playerToken]
  );

  return { connected, sendPayloadViaSocket };
}
