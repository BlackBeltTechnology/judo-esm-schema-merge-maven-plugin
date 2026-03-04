# Development Version and Branch Handling

This document describes the branching strategy, version numbering, and CI/CD pipeline for this project.

## Branches

The versioning policy follows [GitFlow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow).

| Branch Pattern | Purpose |
|----------------|---------|
| `develop` | Main development branch — contains latest development sources of the active version |
| `feature/JNG-NUMBER_short_summary` | Feature branches based on `develop` for new features |
| `(release/)X.Y.Z` | Release branches (the `release/` prefix is reserved for CI) |
| `bugfix/JNG-NUMBER_short_summary` | Bug fixes based on release branches — must also be applied to newer release and develop branches |
| `support/JNG-NUMBER_short_summary` | Support branches based on release branches for minor changes to previous releases |
| `master` | Contains latest released sources of the active version |

### Branch Flow

```mermaid
gitGraph
    commit id: "initial"
    branch develop order: 1
    commit id: "dev-1"
    branch feature/JNG-1 order: 2
    commit id: "feat-1a"
    commit id: "feat-1b"
    checkout develop
    merge feature/JNG-1 id: "merge-feat-1"
    branch feature/JNG-2 order: 3
    commit id: "feat-2a"
    checkout develop
    merge feature/JNG-2 id: "merge-feat-2"
    branch release/1.0-beta1 order: 4
    commit id: "rc-1"
    branch bugfix/JNG-3 order: 5
    commit id: "fix-3"
    checkout release/1.0-beta1
    merge bugfix/JNG-3 id: "merge-fix"
    checkout develop
    merge release/1.0-beta1 id: "merge-release"
    checkout master
    merge release/1.0-beta1 id: "release-1.0"
```

## Version Numbers

Version numbers follow semantic versioning with these rules:

| Scenario | Version Change |
|----------|---------------|
| Starting a `feature/` branch | No version change |
| Starting a release branch from `develop` | 2nd number (minor) incremented on `develop` |
| `bugfix/` branches on release branches | No version change — fixes applied before release |
| `support/` branches | 3rd number (patch) incremented — for minor changes to previous releases |
| `hotfix/` branches | 4th number incremented — applied to both release and master |

## GitHub Action Workflows

### build.yml — Main Build Pipeline

Triggered on pushes to `develop` or pull requests targeting `develop`, `master`, `increment/*`, or `release/*` branches.

```mermaid
flowchart TD
    A["Push / PR trigger"] --> B{"Base branch?"}
    B -->|"master, release/*"| C["Set version from pom.xml<br/>(without -SNAPSHOT)"]
    B -->|"develop, increment/*"| D["Set version:<br/>major.minor.qualifier.date_commitId_branch"]
    C --> E["Build & deploy to Nexus"]
    D --> E
    E --> F["Create git tag v&lt;version&gt;"]
    F --> G{"Base branch?"}
    G -->|"increment/*, release/*"| H["Create tag merge-pr/&lt;version&gt;"]
    H --> I["Trigger merge-pr-tagged.yml"]
    G -->|"develop"| J["Build changelog"]
    J --> K["Create GitHub prerelease"]
```

### merge-pr-tagged.yml — PR Merge Automation

Triggered when a `merge-pr/*` tag is pushed.

```mermaid
flowchart TD
    A["merge-pr/* tag pushed"] --> B["Extract version from tag"]
    B --> C{"Version format?"}
    C -->|"major.minor.qualifier"| D["Merge PR to master"]
    D --> E["Trigger create-release-on-master.yml"]
    C -->|"other"| F["Squash PR to develop"]
    F --> G["Trigger build.yml"]
    H["Delete merge-pr/* tag"] --> I["Done"]
    E --> H
    G --> H
```

### create-release-on-master.yml — Release Publication

Triggered on pushes to `master`.

```mermaid
flowchart LR
    A["Push to master"] --> B["Get version from tag"]
    B --> C["Build changelog"]
    C --> D["Create GitHub release (latest)"]
```

### release.yml — Manual Release

Triggered manually with a given version (or `'auto'` to use the version from pom.xml).

```mermaid
flowchart TD
    A["Manual trigger with version"] --> B{"Version = 'auto'?"}
    B -->|Yes| C["Read version from pom.xml<br/>(strip -SNAPSHOT)"]
    B -->|No| D["Use given version"]
    C --> E["Set next version = qualifier + 1"]
    D --> E
    E --> F["Create PR on master with release version"]
    E --> G["Create PR on develop with next version"]
    F --> H["Trigger build.yml"]
    G --> I["Trigger build.yml"]
```

## How to Develop

Issue tracking uses [JIRA](https://blackbelt.atlassian.net/jira/dashboards).

> **Important:** There is no commit without a ticket number. Every pull request or commit must include `JNG-xxx` in the commit message.
