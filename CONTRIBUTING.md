# Contributing

agentflow-java depends on two sibling repos not published to Maven Central —
build and install them locally first:

```bash
git clone https://github.com/thaicn1712/guardflow-java && (cd guardflow-java && mvn -q install -DskipTests)
git clone https://github.com/thaicn1712/evalflow-java && (cd evalflow-java && mvn -q install -DskipTests)

git clone https://github.com/thaicn1712/agentflow-java
cd agentflow-java
mvn test
```

CI does the same three-step install before testing. New public API needs a test alongside it (`src/test/java/...`).
