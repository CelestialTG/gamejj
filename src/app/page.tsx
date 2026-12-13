import { HeroSection, AboutSection, JoinSection, NewsSection, MomentsSection, CommunitySection, FaqSection, HowToBuySection, SiteFooter } from "@/components/content-sections";
import { ServerMonitor } from "@/components/server-monitor";
import { StoreSection } from "@/components/store-section";
import { CaseSection } from "@/components/case-section";

export const revalidate = 21600;

export default function HomePage() {
  return <main>
    <HeroSection />
    <AboutSection />
    <ServerMonitor />
    <JoinSection />
    <StoreSection />
    <CaseSection />
    <HowToBuySection />
    <NewsSection />
    <MomentsSection />
    <CommunitySection />
    <FaqSection />
    <SiteFooter />
  </main>;
}
