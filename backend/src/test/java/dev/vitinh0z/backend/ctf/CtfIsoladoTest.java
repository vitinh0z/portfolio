package dev.vitinh0z.backend.ctf;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

// O CTF tem falhas de propósito. Esta regra garante que elas não alcançam
// as metas, o admin, os e-mails nem as métricas: o CTF só enxerga o pacote shared.
@AnalyzeClasses(packages = "dev.vitinh0z.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class CtfIsoladoTest {

    @ArchTest
    static final ArchRule ctfNaoEnxergaORestoDaAplicacao = noClasses()
            .that().resideInAPackage("..ctf..")
            .should().dependOnClassesThat().resideInAnyPackage("..goals..", "..config..", "..mail..", "..status..",
                    "org.springframework.security..", "org.springframework.jdbc..", "javax.sql..")
            // O Hasher guarda a HASH_KEY (links de descadastro, IPs). O CTF só usa o Cripto, sem chave.
            .orShould().dependOnClassesThat().haveFullyQualifiedName("dev.vitinh0z.backend.shared.Hasher");

    @ArchTest
    static final ArchRule ninguemUsaOCtf = noClasses()
            .that().resideOutsideOfPackage("..ctf..")
            .should().dependOnClassesThat().resideInAPackage("..ctf..");
}
