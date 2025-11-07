/**
 * Core agent configuration and query function for Legacy Code Dependency Analyzer
 */

import { query } from '@anthropic-ai/claude-agent-sdk';
import { promises as fs } from 'fs';
import { join, resolve, basename } from 'path';
import { SYSTEM_PROMPT } from './prompts/system.js';
import type { AnalysisOptions, AgentResponse, AnalysisReport } from './types.js';

export class DependencyAnalyzerAgent {
  private apiKey: string;

  constructor(apiKey: string) {
    this.apiKey = apiKey;
  }

  /**
   * Analyzes a legacy codebase and generates dependency graphs with modernization insights
   */
  async analyzeDependencies(
    repoPath: string, 
    options: AnalysisOptions = {}
  ): Promise<AgentResponse> {
    try {
      // Validate inputs
      const resolvedPath = resolve(repoPath);
      await this.validateRepoPath(resolvedPath);

      // Set up options with defaults
      const analysisOptions = {
        focusAreas: options.focusAreas || [],
        outputDir: options.outputDir || './outputs',
        targetStack: options.targetStack || 'dotnet',
        includeTestFiles: options.includeTestFiles || false,
        maxDepth: options.maxDepth || 10,
        ...options
      };

      // Ensure output directory exists
      await fs.mkdir(analysisOptions.outputDir, { recursive: true });

      console.log(`🔍 Starting analysis of: ${resolvedPath}`);
      console.log(`📊 Target stack: ${analysisOptions.targetStack.toUpperCase()}`);
      console.log(`📁 Output directory: ${analysisOptions.outputDir}`);

      // Build the analysis prompt
      const analysisPrompt = this.buildAnalysisPrompt(resolvedPath, analysisOptions);

      console.log(`🤖 Initiating Claude analysis...`);
      
      // Set API key as environment variable for SDK
      process.env.ANTHROPIC_API_KEY = this.apiKey;
      
      // Change to the repository directory for file operations
      const originalCwd = process.cwd();
      process.chdir(resolvedPath);
      
      try {
        // Execute the analysis using the Claude Agent SDK with streaming
        const queryResult = query({
          prompt: analysisPrompt,
          options: {
            systemPrompt: SYSTEM_PROMPT,
            allowedTools: ['Read', 'Glob', 'Grep', 'Write'],
            model: 'claude-sonnet-4-5-20250929'
          }
        });

        // Stream and collect messages with real-time progress
        let response = '';
        let toolCallCount = 0;
        let lastToolName = '';
        let filesWritten = 0;
        
        console.log(`   🔍 Starting codebase exploration...`);
        
        for await (const message of queryResult) {
          if (message.type === 'assistant') {
            // Extract text content from the message
            const content = message.message.content;
            if (typeof content === 'string') {
              response += content;
              // Show streaming progress for long responses
              if (content.length > 100) {
                process.stdout.write('.');
              }
            } else if (Array.isArray(content)) {
              // Handle content blocks
              for (const block of content) {
                if (block.type === 'text') {
                  response += block.text;
                  if (block.text.length > 100) {
                    process.stdout.write('.');
                  }
                } else if (block.type === 'tool_use') {
                  // Show tool usage progress
                  const toolName = block.name;
                  if (toolName !== lastToolName) {
                    toolCallCount++;
                    console.log(`\n   🔧 Using ${toolName} tool... (${toolCallCount})`);
                    lastToolName = toolName;
                  }
                  
                  // Show specific progress for different tools
                  if (toolName === 'Glob') {
                    console.log(`      📂 Discovering file structure...`);
                  } else if (toolName === 'Read') {
                    console.log(`      📖 Reading and analyzing files...`);
                  } else if (toolName === 'Grep') {
                    console.log(`      🔍 Searching for dependency patterns...`);
                  } else if (toolName === 'Write') {
                    filesWritten++;
                    console.log(`      📝 Generating output file ${filesWritten}/3...`);
                  }
                }
              }
            }
          } else if (message.type === 'result') {
            // Show completion summary
            console.log(`   ✅ Analysis phase completed`);
          }
        }
        
        if (toolCallCount > 0) {
          console.log(`\n   📊 Completed ${toolCallCount} tool operations`);
        }
        
        if (filesWritten > 0) {
          console.log(`   📁 Generated ${filesWritten} output files`);
        }

        console.log(`✅ Analysis completed successfully`);

        // Parse and return the response
        return await this.parseAgentResponse(response, analysisOptions.outputDir);

      } finally {
        // Restore original working directory
        process.chdir(originalCwd);
      }

    } catch (error) {
      console.error(`❌ Analysis failed:`, error);
      return {
        success: false,
        error: error instanceof Error ? error.message : 'Unknown error occurred',
        warnings: []
      };
    }
  }

  /**
   * Validates that the repository path exists and is accessible
   */
  private async validateRepoPath(repoPath: string): Promise<void> {
    try {
      const stats = await fs.stat(repoPath);
      if (!stats.isDirectory()) {
        throw new Error(`Path ${repoPath} is not a directory`);
      }
    } catch (error) {
      if (error instanceof Error && 'code' in error && error.code === 'ENOENT') {
        throw new Error(`Repository path does not exist: ${repoPath}`);
      }
      throw error;
    }
  }

  /**
   * Builds the comprehensive analysis prompt for the agent
   */
  private buildAnalysisPrompt(repoPath: string, options: AnalysisOptions): string {
    const repoName = basename(repoPath);
    const absoluteOutputDir = resolve(options.outputDir || './outputs');
    
    return `# Legacy Codebase Analysis Request

## Repository Information
- **Path**: ${repoPath}
- **Name**: ${repoName}
- **Target Modernization Stack**: ${options.targetStack?.toUpperCase()}
- **Output Directory**: ${absoluteOutputDir}

## Analysis Requirements

Please perform a comprehensive dependency analysis of this legacy codebase. Follow your systematic analysis workflow:

### Phase 1: Codebase Exploration
1. Use **Glob** to discover the file structure and identify primary programming languages
2. Use **Read** to examine key configuration files (pom.xml, web.xml, build.gradle, etc.)
3. Use **Grep** to find dependency patterns, imports, and architectural clues
4. Identify the main entry points and architectural layers

### Phase 2: Dependency Mapping
1. Map all import/include relationships between modules
2. Build a mental model of the dependency graph
3. Identify circular dependencies using logical analysis
4. Calculate coupling strength between components
5. Detect god classes and architectural bottlenecks

### Phase 3: Anti-Pattern Detection
Look for and document:
- Circular dependencies between modules/packages
- God classes with excessive responsibilities
- Tight coupling between architectural layers
- Missing abstractions and interface segregation violations
- Transaction script anti-patterns
- Anemic domain models

### Phase 4: Modernization Analysis
1. Identify natural microservice boundaries based on domain cohesion
2. Map legacy patterns to modern .NET equivalents
3. Assess technical debt and refactoring priorities
4. Estimate migration effort and complexity

### Phase 5: Output Generation
**CRITICAL**: You MUST generate exactly these three files using the Write tool with the absolute paths provided:

1. **Write file: ${absoluteOutputDir}/dependency-graph.mmd**
   Create a Mermaid diagram showing:
   - All major modules/classes as nodes
   - Dependencies as directed edges
   - Circular dependencies highlighted in red
   - Suggested microservice boundaries as subgraphs
   - Clear legend and proper formatting

2. **Write file: ${absoluteOutputDir}/analysis-report.json**
   Create a complete structured JSON report with ALL required sections:
   - metadata: { analyzedAt, repoPath, totalFiles, totalLines, languages, analysisVersion, agentModel }
   - metrics: { totalModules, circularDependencies, avgCouplingScore, godClasses, maxDependencyDepth, technicalDebtRatio, maintainabilityIndex }
   - findings: { circularDependencies[], godClasses[], tightCoupling[], suggestedBoundaries[], antiPatterns[] }
   - modernizationPath: { priority, estimatedEffort, estimatedCost, dotnetRecommendations[], migrationSteps[], riskAssessment }
   - topRefactoringPriorities: Array of prioritized issues with .NET solutions
   - executiveSummary: { overallHealth, keyFindings[], recommendedActions[], estimatedROI }

3. **Write file: ${absoluteOutputDir}/modernization-summary.md**
   Create an executive summary including:
   - Architecture health assessment
   - Top critical issues and recommendations
   - .NET modernization roadmap with phases
   - Cost/benefit analysis and ROI projections
   - Success metrics and KPIs

**IMPORTANT**: Use the Write tool with these exact file paths. Do not use relative paths.

${options.focusAreas && options.focusAreas.length > 0 ? `
### Special Focus Areas
Pay particular attention to these areas:
${options.focusAreas.map(area => `- ${area}`).join('\\n')}
` : ''}

## Expected Deliverables

Your analysis should result in:
- ✅ Visual dependency graph clearly showing problem areas
- ✅ Quantified metrics for technical debt and coupling
- ✅ Specific .NET modernization recommendations
- ✅ Prioritized refactoring roadmap
- ✅ Business-focused executive summary

Begin your analysis now. Take your time to be thorough and accurate - this will guide critical business decisions for enterprise modernization.`;
  }

  /**
   * Parses the agent response and validates outputs
   */
  private async parseAgentResponse(response: string, outputDir: string): Promise<AgentResponse> {
    const warnings: string[] = [];
    
    try {
      // Check if expected files were generated
      const expectedFiles = [
        'dependency-graph.mmd',
        'analysis-report.json', 
        'modernization-summary.md'
      ];

      let mermaidDiagram: string | undefined;
      let report: AnalysisReport | undefined;
      let markdownSummary: string | undefined;

      for (const fileName of expectedFiles) {
        const filePath = join(outputDir, fileName);
        try {
          const content = await fs.readFile(filePath, 'utf-8');
          
          switch (fileName) {
            case 'dependency-graph.mmd':
              mermaidDiagram = content;
              break;
            case 'analysis-report.json':
              try {
                report = JSON.parse(content) as AnalysisReport;
              } catch (parseError) {
                warnings.push(`Failed to parse analysis-report.json: ${parseError}`);
              }
              break;
            case 'modernization-summary.md':
              markdownSummary = content;
              break;
          }
        } catch (fileError) {
          warnings.push(`Expected file not found: ${fileName}`);
        }
      }

      // Validate the report structure
      if (report) {
        this.validateReportStructure(report, warnings);
      }

      return {
        success: true,
        report,
        mermaidDiagram,
        markdownSummary,
        warnings: warnings.length > 0 ? warnings : undefined
      };

    } catch (error) {
      return {
        success: false,
        error: `Failed to parse agent response: ${error instanceof Error ? error.message : 'Unknown error'}`,
        warnings
      };
    }
  }

  /**
   * Validates the structure of the analysis report
   */
  private validateReportStructure(report: AnalysisReport, warnings: string[]): void {
    const requiredSections = [
      'metadata',
      'metrics', 
      'findings',
      'modernizationPath',
      'topRefactoringPriorities',
      'executiveSummary'
    ];

    for (const section of requiredSections) {
      if (!(section in report)) {
        warnings.push(`Missing required report section: ${section}`);
      }
    }

    // Validate metrics are reasonable
    if (report.metrics) {
      if (report.metrics.avgCouplingScore < 0 || report.metrics.avgCouplingScore > 100) {
        warnings.push('Invalid coupling score - should be between 0-100');
      }
      if (report.metrics.totalModules < 0) {
        warnings.push('Invalid module count - should be positive');
      }
    }

    // Validate findings structure
    if (report.findings) {
      if (!Array.isArray(report.findings.circularDependencies)) {
        warnings.push('Circular dependencies should be an array');
      }
      if (!Array.isArray(report.findings.godClasses)) {
        warnings.push('God classes should be an array');
      }
    }
  }

  /**
   * Get analysis summary for quick overview
   */
  async getAnalysisSummary(outputDir: string): Promise<{
    reportExists: boolean;
    fileCount?: number;
    issueCount?: number;
    overallHealth?: string;
  }> {
    try {
      const reportPath = join(outputDir, 'analysis-report.json');
      const content = await fs.readFile(reportPath, 'utf-8');
      const report = JSON.parse(content) as AnalysisReport;

      const issueCount = 
        (report.findings?.circularDependencies?.length || 0) +
        (report.findings?.godClasses?.length || 0) +
        (report.findings?.tightCoupling?.length || 0);

      return {
        reportExists: true,
        fileCount: report.metadata?.totalFiles,
        issueCount,
        overallHealth: report.executiveSummary?.overallHealth
      };
    } catch {
      return { reportExists: false };
    }
  }
}