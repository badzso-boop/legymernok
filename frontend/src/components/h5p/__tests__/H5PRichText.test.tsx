import { render } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import H5PRichText from "../shared/H5PRichText";
import { htmlToPlainText, plainTextToHtml } from "../shared/html";

describe("H5PRichText", () => {
  it("renders allowed formatting tags", () => {
    const { container } = render(<H5PRichText html="<p>Mi <strong>hajtja</strong> a <em>rakétát</em>?</p>" />);
    expect(container.querySelector("p")).not.toBeNull();
    expect(container.querySelector("strong")?.textContent).toBe("hajtja");
    expect(container.querySelector("em")?.textContent).toBe("rakétát");
  });

  it("drops scripts, event handlers and dangerous elements", () => {
    const { container } = render(
      <H5PRichText html={'<p onclick="alert(1)">ok</p><script>alert(1)</script><img src=x onerror="alert(1)"><iframe src="https://evil"></iframe><a href="javascript:alert(1)">link</a>'} />,
    );
    expect(container.innerHTML).not.toMatch(/script|onerror|onclick|iframe|<img|href/i);
    expect(container.textContent).toContain("ok");
    expect(container.textContent).toContain("link");
  });

  it("converts between plain text and escaped H5P html", () => {
    const html = plainTextToHtml("első sor\n<b>második</b> & \"idézet\"\n\n");
    expect(html).toBe("<p>első sor</p>\n<p>&lt;b&gt;második&lt;/b&gt; &amp; &quot;idézet&quot;</p>");
    expect(htmlToPlainText(html)).toBe("első sor\n<b>második</b> & \"idézet\"");
    expect(htmlToPlainText("<div>A</div>\n<div>B<br>C</div>")).toBe("A\nB\nC");
  });
});
