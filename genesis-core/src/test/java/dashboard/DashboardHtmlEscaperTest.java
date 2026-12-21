package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.dashboard.technology.springmvc.metadata.DashboardHtmlEscaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardHtmlEscaperTest {

    @Test
    void escapesTextWithoutChangingItsBrowserVisibleValue() {
        assertEquals("", DashboardHtmlEscaper.escapeText(null));
        assertEquals("", DashboardHtmlEscaper.escapeText(""));
        assertEquals("Crème brûlée, l'été &amp; déjà &lt;em&gt;test&lt;/em&gt;",
                DashboardHtmlEscaper.escapeText("Crème brûlée, l'été & déjà <em>test</em>"));
        assertEquals("&amp;lt; &amp; &lt; &gt;",
                DashboardHtmlEscaper.escapeText("&lt; & < >"));
        assertEquals("\"double\" 'simple'",
                DashboardHtmlEscaper.escapeText("\"double\" 'simple'"));
        assertEquals(
                "&#36;&#123;projectName&#125; &#123;&#123;newline&#125;&#125; "
                        + "&#123;&#123;removeLine&#125;&#125; &#123;&#123;#if true&#125;&#125; "
                        + "&#36;&#91;thymeleafDollar&#93; &#91;&#91;&#36;&#123;projectName&#125;&#93;&#93;",
                DashboardHtmlEscaper.escapeText(
                        "${projectName} {{newline}} {{removeLine}} {{#if true}} "
                                + "$[thymeleafDollar] [[${projectName}]]"));
    }

    @Test
    void escapesAttributeValuesAndGenesisOrThymeleafExpressions() {
        assertEquals("", DashboardHtmlEscaper.escapeAttribute(null));
        assertEquals("", DashboardHtmlEscaper.escapeAttribute(""));
        assertEquals("Crème brûlée, l&#39;été &amp; déjà",
                DashboardHtmlEscaper.escapeAttribute("Crème brûlée, l'été & déjà"));
        assertEquals("&quot;double&quot; &#39;simple&#39; &lt;em&gt;test&lt;/em&gt;",
                DashboardHtmlEscaper.escapeAttribute("\"double\" 'simple' <em>test</em>"));
        assertEquals(
                "&#36;&#123;projectName&#125; &#123;&#123;newline&#125;&#125; "
                        + "&#123;&#123;removeLine&#125;&#125; &#123;&#123;#if true&#125;&#125; "
                        + "&#36;&#91;thymeleafDollar&#93; &#91;&#91;&#36;&#123;projectName&#125;&#93;&#93;",
                DashboardHtmlEscaper.escapeAttribute(
                        "${projectName} {{newline}} {{removeLine}} {{#if true}} "
                                + "$[thymeleafDollar] [[${projectName}]]"));
    }
}
