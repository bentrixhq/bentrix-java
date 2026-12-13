package net.bentrix;

/** A tool ran and answered isError: the product's own sentence, verbatim. */
public final class ToolException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public final String tool;

    public ToolException(String tool, String message) {
        super(tool + ": " + message);
        this.tool = tool;
    }
}
