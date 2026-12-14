import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "PokéSim Arena — 1v1 Battle Simulator",
  description:
    "Authoritative Java + Next.js Pokémon Battle Simulator for PvE and real-time Room-Code PvP.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body className="font-sans antialiased selection:bg-amber-400/30 selection:text-amber-100">
        {children}
      </body>
    </html>
  );
}
