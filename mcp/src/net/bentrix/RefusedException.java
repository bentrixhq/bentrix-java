package net.bentrix;

/** A refusal raised, when the workbench was opened with raiseRefusals: the answer is on it. */
public final class RefusedException extends BentrixException {
    private static final long serialVersionUID = 1L;

    public final transient Bench.Answer answer;

    RefusedException(Bench.Answer answer) {
        super(answer.reason != null ? answer.reason : answer.outcome);
        this.answer = answer;
    }
}
