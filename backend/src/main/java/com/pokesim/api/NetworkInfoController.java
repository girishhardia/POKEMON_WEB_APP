package com.pokesim.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.*;

@RestController
@RequestMapping("/api/network")
public class NetworkInfoController {

    private final int backendPort;
    private final int frontendPort;

    public NetworkInfoController(
            @Value("${server.port:8080}") int backendPort,
            @Value("${app.frontend-port:3000}") int frontendPort
    ) {
        this.backendPort = backendPort;
        this.frontendPort = frontendPort;
    }

    @GetMapping("/lan-info")
    public LanInfoDTO getLanInfo() {
        List<CandidateIp> candidates = discoverLanIps();
        List<String> ips = candidates.stream().map(CandidateIp::ip).distinct().toList();
        String primaryIp = ips.isEmpty() ? null : ips.get(0);
        String primaryFrontendUrl = primaryIp == null
                ? null
                : "http://" + primaryIp + ":" + frontendPort;
        return new LanInfoDTO(backendPort, frontendPort, primaryIp, ips, primaryFrontendUrl);
    }

    private List<CandidateIp> discoverLanIps() {
        List<CandidateIp> results = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface nif = interfaces.nextElement();
                if (!nif.isUp() || nif.isLoopback() || nif.isVirtual()) {
                    continue;
                }
                String label = ((nif.getName() == null ? "" : nif.getName()) + " "
                        + (nif.getDisplayName() == null ? "" : nif.getDisplayName())).toLowerCase(Locale.ROOT);
                if (isVirtualAdapterLabel(label)) {
                    continue;
                }
                int score = scoreInterface(label);
                Enumeration<InetAddress> addrs = nif.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address ipv4 && !ipv4.isLoopbackAddress() && ipv4.isSiteLocalAddress()) {
                        String hostAddr = ipv4.getHostAddress();
                        int ipBonus = hostAddr.startsWith("192.168.") ? 50 : (hostAddr.startsWith("10.") ? 30 : 10);
                        results.add(new CandidateIp(hostAddr, score + ipBonus));
                    }
                }
            }
        } catch (SocketException ignored) {
            // fallback to empty list
        }
        results.sort(Comparator.comparingInt(CandidateIp::score).reversed());
        return results;
    }

    private static boolean isVirtualAdapterLabel(String label) {
        return label.contains("vethernet")
                || label.contains("hyper-v")
                || label.contains("wsl")
                || label.contains("vmware")
                || label.contains("virtualbox")
                || label.contains("vbox")
                || label.contains("docker")
                || label.contains("loopback");
    }

    private static int scoreInterface(String label) {
        if (label.contains("wi-fi") || label.contains("wifi") || label.contains("wlan") || label.contains("wireless")) {
            return 100;
        }
        if (label.contains("ethernet") || label.contains("eth") || label.contains("en0")) {
            return 60;
        }
        return 20;
    }

    private record CandidateIp(String ip, int score) {
    }

    public record LanInfoDTO(
            int backendPort,
            int frontendPort,
            String primaryIp,
            List<String> lanIps,
            String primaryFrontendUrl
    ) {
    }
}
