export type AiProviderId =
  | 'gemini'
  | 'openai_gpt'
  | 'anthropic_claude'
  | 'deepseek'
  | 'xai_grok'
  | 'multi_brain';

export type AssistantLanguage = 'en' | 'hi' | 'hinglish';

export type AssistantPersonality =
  | 'calm_professional'
  | 'expressive_friendly'
  | 'concise_tactical';

export interface BrainDescriptor {
  id: AiProviderId;
  brainLabel: string;
  providerName: string;
  statusLabel: string;
  description: string;
}

export interface ApprovalRequest {
  title: string;
  whatToDo: string;
  whyToDo: string;
  requiredPermissions: string;
  potentialChanges: string;
  onApproved: () => void;
}

export interface BrowserTelemetry {
  online: boolean;
  batteryLabel: string;
  cpuThreadsLabel: string;
  ramLabel: string;
  storageLabel: string;
}

export interface NandoWebSettings {
  activeBrain: AiProviderId;
  language: AssistantLanguage;
  personality: AssistantPersonality;
  animationsEnabled: boolean;
  memoryPaused: boolean;
}
