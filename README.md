# Legacy Code Dependency Analyzer Agent

🔍 **AI-Powered Legacy Code Analysis for Enterprise Modernization**

An intelligent agent built with the Claude Agent SDK that analyzes legacy codebases (Java, COBOL, VB6, PowerBuilder) and generates visual dependency graphs with actionable .NET modernization insights. Perfect for enterprise consultancy teams helping clients modernize their technology stacks.

![Agent Demo](https://img.shields.io/badge/Agent-Claude%20SDK-blue) ![TypeScript](https://img.shields.io/badge/TypeScript-4.9+-blue) ![Node.js](https://img.shields.io/badge/Node.js-18+-green) ![Status](https://img.shields.io/badge/Status-MVP%20Ready-brightgreen)

## 🚀 Features

- **🤖 AI-Powered Analysis**: Uses Claude Sonnet 4.5 for deep code understanding
- **📊 Visual Dependency Graphs**: Generates Mermaid diagrams showing architecture relationships
- **🔍 Anti-Pattern Detection**: Identifies circular dependencies, god classes, and tight coupling
- **📋 Structured Reporting**: Produces JSON reports with quantified metrics
- **🎯 .NET Modernization Focus**: Provides specific recommendations for migrating to modern .NET
- **📈 Executive Summaries**: Business-friendly reports with ROI projections
- **⚡ 5-Minute Demo Ready**: Perfect for client presentations and stakeholder meetings

## 🏗 Architecture Overview

```mermaid
graph TD
    A[CLI Interface] --> B[DependencyAnalyzerAgent]
    B --> C[Claude Agent SDK]
    C --> D[System Prompt]
    C --> E[Tool Ecosystem]
    E --> F[Read Files]
    E --> G[Search Code]
    E --> H[Generate Reports]
    
    B --> I[Output Generator]
    I --> J[Mermaid Diagrams]
    I --> K[JSON Reports]
    I --> L[Markdown Summaries]
    
    style A fill:#e1f5fe
    style B fill:#f3e5f5
    style C fill:#e8f5e8
    style I fill:#fff3e0
```

## 📋 Prerequisites

- **Node.js 18+** - [Download here](https://nodejs.org/)
- **TypeScript** - Installed automatically with dependencies
- **Anthropic API Key** - [Get yours here](https://console.anthropic.com/)
- **VS Code** (recommended) - For viewing Mermaid diagrams with [Mermaid Preview](https://marketplace.visualstudio.com/items?itemName=bierner.markdown-mermaid)

## ⚡ Quick Start

### 1. Installation

```bash
# Clone the repository
git clone https://github.com/your-org/legacy-dependency-analyzer-agent
cd legacy-dependency-analyzer-agent

# Install dependencies
npm install

# Set up environment
cp .env.example .env
```

### 2. Configuration

Edit the `.env` file and add your Anthropic API key:

```env
ANTHROPIC_API_KEY=your_api_key_here
```

### 3. Run Demo

```bash
# Run the demo with provided legacy Java codebase
npm run demo

# Or analyze any codebase
npm start /path/to/your/legacy/code
```

### 4. View Results

The agent generates three key outputs in the `./outputs` directory:

- **📈 `dependency-graph.mmd`** - Visual dependency graph (open in VS Code)
- **📋 `analysis-report.json`** - Complete structured analysis
- **📄 `modernization-summary.md`** - Executive summary with recommendations

## 📖 Usage Examples

### Basic Analysis
```bash
npm start ./legacy-java-app
```

### Advanced Analysis
```bash
npm start ./enterprise-cobol-system --output ./reports --target dotnet --focus security,performance
```

### With Custom Options
```bash
npm start ./legacy-app \
  --output ./client-reports \
  --target dotnet \
  --focus architecture,security \
  --include-tests \
  --max-depth 15
```

## 🎯 Command Line Options

| Option | Short | Description | Default |
|--------|-------|-------------|---------|
| `--output` | `-o` | Output directory for reports | `./outputs` |
| `--target` | `-t` | Target modernization stack (`dotnet`, `java`, `nodejs`) | `dotnet` |
| `--focus` | `-f` | Focus areas (comma-separated) | `[]` |
| `--include-tests` | | Include test files in analysis | `false` |
| `--max-depth` | | Maximum dependency depth to analyze | `10` |
| `--help` | `-h` | Show help message | |

### Focus Areas
- `security` - Security vulnerabilities and improvements
- `performance` - Performance bottlenecks and optimizations  
- `architecture` - Architectural patterns and violations
- `maintainability` - Code maintainability metrics
- `testing` - Test coverage and quality analysis

## 📊 Sample Output

### Dependency Graph (Mermaid)
```mermaid
graph TD
    subgraph "Order Service"
        A[OrderController]
        B[OrderService] 
        C[OrderRepository]
    end
    
    subgraph "Customer Service"
        D[CustomerController]
        E[CustomerService]
        F[CustomerRepository]
    end
    
    G[ApplicationUtility]
    
    A --> B
    B --> C
    B --> E
    D --> E
    E --> F
    B --> G
    E --> G
    C --> G
    
    style G fill:#ff9999
    style B fill:#ffeb3b
    style E fill:#ffeb3b
```

### Analysis Report Structure
```json
{
  "metadata": {
    "analyzedAt": "2024-11-07T10:30:00Z",
    "totalFiles": 47,
    "totalLines": 12543,
    "languages": ["java", "xml"]
  },
  "metrics": {
    "circularDependencies": 2,
    "avgCouplingScore": 73,
    "godClasses": 1,
    "technicalDebtRatio": 45
  },
  "findings": {
    "circularDependencies": [
      {
        "modules": ["OrderService", "CustomerService"],
        "severity": "high",
        "description": "Services depend on each other directly"
      }
    ],
    "godClasses": [
      {
        "name": "ApplicationUtility", 
        "dependentCount": 15,
        "linesOfCode": 892,
        "reason": "Contains utilities for multiple domains"
      }
    ]
  },
  "modernizationPath": {
    "priority": "High",
    "estimatedEffort": "6-12 months",
    "dotnetRecommendations": [
      "Implement microservices architecture with ASP.NET Core",
      "Use Entity Framework Core for data access",
      "Apply CQRS pattern with MediatR for complex operations"
    ]
  }
}
```

## 🏢 Enterprise Use Cases

### Digital Consultancy Scenarios
1. **Client Assessment** - Quickly evaluate legacy systems during sales process
2. **Project Planning** - Generate detailed modernization roadmaps
3. **Risk Analysis** - Identify technical debt and migration risks
4. **Cost Estimation** - Provide data-driven effort estimates
5. **Stakeholder Reporting** - Create executive-friendly summaries

### Technology Stacks Supported

#### Legacy Technologies
- ☕ **Java** - Spring, Struts, JSF, Enterprise JavaBeans
- 🏛 **COBOL** - Mainframe, CICS, DB2, IMS systems
- 📊 **VB6** - Visual Basic 6, ActiveX, COM components  
- 🔧 **PowerBuilder** - DataWindows, PowerScript
- 🌐 **Classic ASP** - VBScript, JScript, COM+

#### Modern Target Stacks
- 🚀 **.NET** (Primary) - ASP.NET Core, Entity Framework, Microservices
- ☕ **Java** - Spring Boot, Spring Cloud, Microservices
- 🟢 **Node.js** - Express, NestJS, TypeScript

## 🛠 Development

### Project Structure
```
/
├── src/
│   ├── index.ts          # CLI entry point
│   ├── agent.ts          # Main agent logic
│   ├── types.ts          # TypeScript interfaces
│   └── prompts/
│       └── system.ts     # System prompt
├── test-repos/           # Sample legacy codebases
│   └── legacy-java-app/  # Demo Java application
├── outputs/              # Generated reports
├── .env.example          # Environment template
└── README.md
```

### Building and Testing

```bash
# Build TypeScript
npm run build

# Run in development mode
npm run dev

# Clean outputs
npm run clean

# Setup project
npm run setup
```

### Extending the Agent

#### Adding New Language Support
1. Extend the system prompt in `src/prompts/system.ts`
2. Add language-specific patterns to the analysis logic
3. Update the TypeScript interfaces in `src/types.ts`
4. Create test repositories for the new language

#### Custom Analysis Rules
The system prompt can be customized to add:
- Industry-specific patterns (finance, healthcare, retail)
- Company-specific coding standards
- Custom anti-pattern detection
- Specialized modernization targets

## 🎬 Demo Script

Perfect 5-minute demonstration for clients:

```bash
# 1. Setup (30 seconds)
cd legacy-dependency-analyzer-agent
npm install
cp .env.example .env
# Edit .env with API key

# 2. Run Analysis (3 minutes)
npm run demo
echo "Analyzing legacy e-commerce application..."

# 3. Show Results (90 seconds)
code outputs/dependency-graph.mmd
cat outputs/analysis-report.json | jq '.metrics'
cat outputs/modernization-summary.md
```

### Demo Talking Points
- **AI-Powered**: "This uses Claude Sonnet 4.5 to understand complex legacy code"
- **Comprehensive**: "Analyzes architecture, dependencies, and technical debt"
- **Actionable**: "Provides specific .NET modernization recommendations"
- **Business Value**: "Quantifies technical debt and estimates modernization ROI"

## 📈 Business Value

### For Enterprise Clients
- **🎯 Clear Modernization Roadmap** - Step-by-step migration plan
- **💰 Cost Visibility** - Accurate effort and budget estimates  
- **⚠️ Risk Mitigation** - Early identification of critical issues
- **📊 Progress Tracking** - Measurable modernization metrics
- **🏛 Executive Buy-in** - Business-focused reports and ROI analysis

### For Consultancy Teams
- **⚡ Faster Assessments** - Reduce manual analysis time by 80%
- **🎯 Accurate Proposals** - Data-driven project estimates
- **🏆 Competitive Advantage** - AI-powered analysis capabilities
- **📈 Scalable Process** - Standardized assessment methodology
- **💼 Client Confidence** - Professional, detailed reporting

## 🔧 Troubleshooting

### Common Issues

#### API Key Problems
```bash
❌ Missing ANTHROPIC_API_KEY environment variable
```
**Solution**: Ensure your `.env` file contains a valid API key from Anthropic Console.

#### Node.js Version
```bash
❌ Node.js 18+ required, but found v16.x.x
```
**Solution**: Upgrade Node.js to version 18 or higher.

#### Analysis Timeout
```bash
❌ Analysis failed after 600s
```
**Solution**: Large codebases may need `--max-depth` reduction or focus area specification.

#### Memory Issues
```bash
❌ JavaScript heap out of memory
```
**Solution**: Set Node.js memory limit: `export NODE_OPTIONS="--max-old-space-size=8192"`

### Getting Help

- 📋 **Issues**: [GitHub Issues](https://github.com/your-org/legacy-dependency-analyzer-agent/issues)
- 💬 **Discussions**: [GitHub Discussions](https://github.com/your-org/legacy-dependency-analyzer-agent/discussions)
- 📧 **Enterprise Support**: enterprise@yourcompany.com
- 📖 **Claude SDK Docs**: [Official Documentation](https://docs.claude.com/en/api/agent-sdk/overview)

## 🚀 Roadmap

### Upcoming Features (Q1 2025)
- **🔌 MCP Integration** - Connect to external databases and APIs
- **🌐 Web Dashboard** - Interactive HTML reports with charts
- **🔄 CI/CD Integration** - GitHub Actions and Azure DevOps support
- **📱 Mobile Reports** - Responsive executive summaries
- **🧪 Testing Analysis** - Test coverage and quality assessment

### Future Enhancements (Q2-Q4 2025)
- **🤖 Multi-Language Models** - Support for specialized coding models
- **💾 Database Schema Analysis** - Include database modernization
- **🔐 Security Scanning** - Vulnerability detection and remediation
- **📊 Cost Calculator** - Cloud migration cost estimates
- **🏗 Architecture Generator** - Auto-generate .NET project structure

## 📄 License

MIT License - see [LICENSE](LICENSE) file for details.

## 🤝 Contributing

We welcome contributions! Please see [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 🙏 Acknowledgments

- **Anthropic** for the Claude Agent SDK
- **Enterprise Consultancy Community** for requirements and feedback
- **Open Source Contributors** for tools and libraries used

---

## 📞 Contact

**Enterprise Consultancy Team**
- 🌐 Website: [yourcompany.com](https://yourcompany.com)
- 📧 Email: info@yourcompany.com
- 💼 LinkedIn: [Company Page](https://linkedin.com/company/yourcompany)
- 🐦 Twitter: [@YourCompany](https://twitter.com/yourcompany)

---

*Built with ❤️ by enterprise consultancy experts for the legacy modernization community.*