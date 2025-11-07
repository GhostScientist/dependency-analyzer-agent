#!/usr/bin/env node

/**
 * CLI interface for Legacy Code Dependency Analyzer Agent
 */

import { config } from 'dotenv';
import { DependencyAnalyzerAgent } from './agent.js';
import type { AnalysisOptions } from './types.js';
import { promises as fs } from 'fs';
import { join } from 'path';

// Load environment variables
config();

/**
 * Display usage information
 */
function showUsage(): void {
  console.log(`
🔍 Legacy Code Dependency Analyzer Agent
Enterprise consultancy tool for analyzing legacy codebases and generating .NET modernization insights

USAGE:
  npm start <repository-path> [options]

ARGUMENTS:
  repository-path    Path to the legacy codebase to analyze (required)

OPTIONS:
  --output, -o       Output directory for generated reports (default: ./outputs)
  --target, -t       Target modernization stack: dotnet|java|nodejs (default: dotnet)
  --focus, -f        Focus areas (comma-separated): security,performance,architecture
  --include-tests    Include test files in analysis (default: false)
  --max-depth        Maximum dependency depth to analyze (default: 10)
  --help, -h         Show this help message

EXAMPLES:
  npm start ./legacy-java-app
  npm start /path/to/cobol/project --output ./reports --target dotnet
  npm start ./enterprise-app --focus security,performance --include-tests

OUTPUTS:
  📊 dependency-graph.mmd       - Visual dependency graph (Mermaid format)
  📋 analysis-report.json       - Complete structured analysis
  📄 modernization-summary.md   - Executive summary and recommendations

SETUP:
  1. Copy .env.example to .env
  2. Set your ANTHROPIC_API_KEY in .env
  3. Run: npm install
  4. Run: npm start ./test-repos/legacy-java-app

For more information, visit: https://github.com/your-org/legacy-dependency-analyzer-agent
`);
}

/**
 * Parse command line arguments
 */
function parseArguments(args: string[]): { 
  repoPath?: string; 
  options: AnalysisOptions; 
  showHelp: boolean; 
} {
  const options: AnalysisOptions = {
    outputDir: './outputs',
    targetStack: 'dotnet',
    focusAreas: [],
    includeTestFiles: false,
    maxDepth: 10
  };

  let repoPath: string | undefined;
  let showHelp = false;

  for (let i = 0; i < args.length; i++) {
    const arg = args[i];
    
    switch (arg) {
      case '--help':
      case '-h':
        showHelp = true;
        break;
        
      case '--output':
      case '-o':
        if (i + 1 < args.length) {
          options.outputDir = args[++i];
        } else {
          throw new Error('--output requires a directory path');
        }
        break;
        
      case '--target':
      case '-t':
        if (i + 1 < args.length) {
          const target = args[++i];
          if (['dotnet', 'java', 'nodejs'].includes(target)) {
            options.targetStack = target as 'dotnet' | 'java' | 'nodejs';
          } else {
            throw new Error('--target must be one of: dotnet, java, nodejs');
          }
        } else {
          throw new Error('--target requires a value');
        }
        break;
        
      case '--focus':
      case '-f':
        if (i + 1 < args.length) {
          options.focusAreas = args[++i].split(',').map(area => area.trim());
        } else {
          throw new Error('--focus requires a comma-separated list');
        }
        break;
        
      case '--include-tests':
        options.includeTestFiles = true;
        break;
        
      case '--max-depth':
        if (i + 1 < args.length) {
          const depth = parseInt(args[++i], 10);
          if (isNaN(depth) || depth < 1) {
            throw new Error('--max-depth must be a positive number');
          }
          options.maxDepth = depth;
        } else {
          throw new Error('--max-depth requires a number');
        }
        break;
        
      default:
        if (!arg.startsWith('-') && !repoPath) {
          repoPath = arg;
        } else if (arg.startsWith('-')) {
          throw new Error(`Unknown option: ${arg}`);
        }
        break;
    }
  }

  return { repoPath, options, showHelp };
}

/**
 * Validate environment and prerequisites
 */
async function validateEnvironment(): Promise<string> {
  const apiKey = process.env.ANTHROPIC_API_KEY;
  
  if (!apiKey) {
    console.error(`❌ Missing ANTHROPIC_API_KEY environment variable`);
    console.error(`   Please copy .env.example to .env and set your API key`);
    console.error(`   Get your API key from: https://console.anthropic.com/`);
    process.exit(1);
  }

  // Check Node.js version
  const nodeVersion = process.version;
  const majorVersion = parseInt(nodeVersion.slice(1).split('.')[0], 10);
  if (majorVersion < 18) {
    console.error(`❌ Node.js 18+ required, but found ${nodeVersion}`);
    process.exit(1);
  }

  return apiKey;
}

/**
 * Display analysis progress and results
 */
async function displayResults(outputDir: string): Promise<void> {
  try {
    const files = await fs.readdir(outputDir);
    const generatedFiles = files.filter(file => 
      file.endsWith('.mmd') || file.endsWith('.json') || file.endsWith('.md')
    );

    if (generatedFiles.length === 0) {
      console.log(`⚠️  No output files found in ${outputDir}`);
      return;
    }

    console.log(`\\n📊 Analysis Results Generated:`);
    console.log(`   Output directory: ${outputDir}`);
    console.log(``);

    for (const file of generatedFiles.sort()) {
      const filePath = join(outputDir, file);
      const stats = await fs.stat(filePath);
      const sizeKB = Math.round(stats.size / 1024);
      
      let description = '';
      switch (true) {
        case file.endsWith('.mmd'):
          description = '📈 Dependency graph (open in VS Code with Mermaid extension)';
          break;
        case file.endsWith('.json'):
          description = '📋 Structured analysis report';
          break;
        case file.endsWith('.md'):
          description = '📄 Executive summary and recommendations';
          break;
      }
      
      console.log(`   ✅ ${file} (${sizeKB}KB) - ${description}`);
    }

    console.log(`\\n💡 Next Steps:`);
    console.log(`   1. View the dependency graph: code ${join(outputDir, 'dependency-graph.mmd')}`);
    console.log(`   2. Review analysis report: cat ${join(outputDir, 'analysis-report.json')}`);
    console.log(`   3. Read executive summary: cat ${join(outputDir, 'modernization-summary.md')}`);
    console.log(``);
  } catch (error) {
    console.error(`Error displaying results: ${error}`);
  }
}

/**
 * Main CLI function
 */
async function main(): Promise<void> {
  try {
    console.log(`🚀 Legacy Code Dependency Analyzer Agent v1.0.0`);
    console.log(`   Powered by Claude Agent SDK\\n`);

    // Parse command line arguments
    const args = process.argv.slice(2);
    const { repoPath, options, showHelp } = parseArguments(args);

    if (showHelp) {
      showUsage();
      return;
    }

    if (!repoPath) {
      console.error(`❌ Repository path is required`);
      console.error(`   Run with --help for usage information`);
      process.exit(1);
    }

    // Validate environment
    const apiKey = await validateEnvironment();

    // Create analyzer instance
    const analyzer = new DependencyAnalyzerAgent(apiKey);

    // Display analysis configuration
    console.log(`Configuration:`);
    console.log(`   📁 Repository: ${repoPath}`);
    console.log(`   🎯 Target stack: ${options.targetStack?.toUpperCase()}`);
    console.log(`   📤 Output: ${options.outputDir}`);
    if (options.focusAreas && options.focusAreas.length > 0) {
      console.log(`   🔍 Focus areas: ${options.focusAreas.join(', ')}`);
    }
    console.log(``);

    // Start analysis with progress indicator
    const startTime = Date.now();
    console.log(`⏳ Analysis in progress... (this may take 2-5 minutes)`);
    console.log(`   🤖 Agent model: claude-sonnet-4-5-20250929`);
    console.log(`   🔧 Available tools: Read, Glob, Grep, Write`);
    console.log(``);

    // Execute analysis
    const result = await analyzer.analyzeDependencies(repoPath, options);

    const duration = Math.round((Date.now() - startTime) / 1000);

    if (result.success) {
      console.log(`✅ Analysis completed successfully in ${duration}s`);
      
      if (result.warnings && result.warnings.length > 0) {
        console.log(`\\n⚠️  Warnings:`);
        result.warnings.forEach(warning => console.log(`   - ${warning}`));
      }

      await displayResults(options.outputDir || './outputs');

      // Show quick summary if available
      const summary = await analyzer.getAnalysisSummary(options.outputDir || './outputs');
      if (summary.reportExists) {
        console.log(`📈 Quick Summary:`);
        if (summary.fileCount) console.log(`   • Files analyzed: ${summary.fileCount}`);
        if (summary.issueCount !== undefined) console.log(`   • Issues found: ${summary.issueCount}`);
        if (summary.overallHealth) console.log(`   • Overall health: ${summary.overallHealth.toUpperCase()}`);
        console.log(``);
      }

    } else {
      console.error(`❌ Analysis failed after ${duration}s`);
      console.error(`   Error: ${result.error}`);
      
      if (result.warnings && result.warnings.length > 0) {
        console.error(`\\n   Additional warnings:`);
        result.warnings.forEach(warning => console.error(`   - ${warning}`));
      }
      
      process.exit(1);
    }

  } catch (error) {
    console.error(`\\n💥 Unexpected error:`, error);
    console.error(`\\n   Please check your configuration and try again.`);
    console.error(`   If the problem persists, please file an issue at:`);
    console.error(`   https://github.com/your-org/legacy-dependency-analyzer-agent/issues`);
    process.exit(1);
  }
}

// Handle unhandled promise rejections
process.on('unhandledRejection', (reason, promise) => {
  console.error('Unhandled Rejection at:', promise, 'reason:', reason);
  process.exit(1);
});

// Handle uncaught exceptions
process.on('uncaughtException', (error) => {
  console.error('Uncaught Exception:', error);
  process.exit(1);
});

// Run the CLI
if (import.meta.url === `file://${process.argv[1]}`) {
  main();
}