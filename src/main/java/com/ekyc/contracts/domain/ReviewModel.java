package com.ekyc.contracts.domain;

/**
 * How a bank organises its review queues.
 *
 * <p>Canonical source: PRD §8.1.
 *
 * <table>
 *   <caption>Review models</caption>
 *   <tr><th>Model</th><th>Queues</th><th>Branch scoping</th></tr>
 *   <tr><td>{@code SINGLE_LEVEL}</td><td>One queue per bank</td><td>None</td></tr>
 *   <tr><td>{@code MAKER_CHECKER_BANK}</td><td>Two queues per bank</td><td>None</td></tr>
 *   <tr><td>{@code MAKER_CHECKER_BRANCH}</td><td>Two queues per branch</td>
 *       <td>Users bound to one branch</td></tr>
 * </table>
 *
 * <p><strong>Four-eyes applies to all three models.</strong> A final verdict always requires
 * two distinct people. What differs is the role split and the queue granularity, not the
 * segregation of duties.
 *
 * <p>One consequence has to be stated plainly in client-facing compliance material:
 * {@code SINGLE_LEVEL} gives <em>weaker</em> segregation than Maker → Checker, because in
 * it the two reviewers are generic reviewers rather than two named roles. A bank that
 * chooses it is still getting four-eyes; it is just not getting role separation on top.
 *
 * <p>The value set is contract.
 */
public enum ReviewModel {

    /**
     * One queue per bank. A final verdict still requires two distinct people, but both are
     * generic reviewers rather than a maker and a checker.
     */
    SINGLE_LEVEL,

    /**
     * Two queues per bank: a maker queue and a checker queue.
     *
     * <p>The maker reviews first and may approve or reject. On approval the case moves to
     * the checker queue, where a different person makes the final call.
     */
    MAKER_CHECKER_BANK,

    /**
     * Two queues per branch: a maker queue and a checker queue, per branch.
     *
     * <p>The maker sits at the branch and the checker sits at the bank. Users are bound to
     * one branch, so a branch maker sees only their own branch's cases.
     */
    MAKER_CHECKER_BRANCH
}
