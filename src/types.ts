/**
 * TypeScript interfaces for the Legacy Code Dependency Analyzer Agent
 */

export interface AnalysisOptions {
  focusAreas?: string[];
  outputDir?: string;
  targetStack?: 'dotnet' | 'java' | 'nodejs';
  includeTestFiles?: boolean;
  maxDepth?: number;
}

export interface CircularDependency {
  modules: string[];
  severity: 'low' | 'medium' | 'high' | 'critical';
  description: string;
  path?: string[];
}

export interface GodClass {
  name: string;
  path: string;
  dependentCount: number;
  linesOfCode: number;
  reason: string;
  responsibilities: string[];
}

export interface TightCoupling {
  source: string;
  target: string;
  couplingType: string;
  recommendation: string;
  severity: 'low' | 'medium' | 'high';
}

export interface SuggestedBoundary {
  boundaryName: string;
  modules: string[];
  rationale: string;
  dotnetEquivalent: string;
  estimatedComplexity: 'low' | 'medium' | 'high';
}

export interface MigrationStep {
  step: number;
  description: string;
  dotnetComponents: string[];
  estimatedHours: number;
  dependencies: number[];
  risks: string[];
}

export interface RefactoringPriority {
  rank: number;
  issue: string;
  impact: string;
  effort: string;
  dotnetSolution: string;
  businessValue: 'low' | 'medium' | 'high';
}

export interface AnalysisMetadata {
  analyzedAt: string;
  repoPath: string;
  totalFiles: number;
  totalLines: number;
  languages: string[];
  analysisVersion: string;
  agentModel: string;
}

export interface AnalysisMetrics {
  totalModules: number;
  circularDependencies: number;
  avgCouplingScore: number; // 0-100
  godClasses: number;
  maxDependencyDepth: number;
  technicalDebtRatio: number; // 0-100
  maintainabilityIndex: number; // 0-100
}

export interface ModernizationPath {
  priority: string;
  estimatedEffort: string;
  estimatedCost: string;
  dotnetRecommendations: string[];
  migrationSteps: MigrationStep[];
  riskAssessment: {
    technicalRisks: string[];
    businessRisks: string[];
    mitigationStrategies: string[];
  };
}

export interface AnalysisFindings {
  circularDependencies: CircularDependency[];
  godClasses: GodClass[];
  tightCoupling: TightCoupling[];
  suggestedBoundaries: SuggestedBoundary[];
  antiPatterns: {
    name: string;
    occurrences: number;
    locations: string[];
    description: string;
    dotnetSolution: string;
  }[];
}

export interface AnalysisReport {
  metadata: AnalysisMetadata;
  metrics: AnalysisMetrics;
  findings: AnalysisFindings;
  modernizationPath: ModernizationPath;
  topRefactoringPriorities: RefactoringPriority[];
  executiveSummary: {
    overallHealth: 'poor' | 'fair' | 'good' | 'excellent';
    keyFindings: string[];
    recommendedActions: string[];
    estimatedROI: string;
  };
}

export interface AgentResponse {
  success: boolean;
  report?: AnalysisReport;
  mermaidDiagram?: string;
  markdownSummary?: string;
  error?: string;
  warnings?: string[];
}

export interface FileAnalysis {
  path: string;
  language: string;
  linesOfCode: number;
  imports: string[];
  exports: string[];
  classes: string[];
  functions: string[];
  complexity: number;
  dependencies: string[];
}

export interface DependencyGraph {
  nodes: {
    id: string;
    label: string;
    type: 'class' | 'module' | 'package' | 'service';
    size: number;
    complexity: number;
  }[];
  edges: {
    source: string;
    target: string;
    type: 'import' | 'inheritance' | 'composition' | 'aggregation';
    weight: number;
  }[];
}