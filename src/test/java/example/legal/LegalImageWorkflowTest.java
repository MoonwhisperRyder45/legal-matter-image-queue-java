package example.legal;

import java.time.LocalDate;

public class LegalImageWorkflowTest {
  public static void main(String[] args) {
    LegalImageWorkflow.Matter intake = new LegalImageWorkflow.Matter("MAT-TEST", "img-test", LocalDate.of(2026, 12, 1), "INTAKE");
    LegalImageWorkflow.QueueWorker worker = new LegalImageWorkflow.QueueWorker();
    worker.enqueue(intake);
    if (worker.size() != 1) throw new AssertionError("intake must wait in the backlog");
    LegalImageWorkflow.Matter delivered = intake.queued().delivered();
    if (!"DELIVERED".equals(delivered.status()) || !delivered.deadline().equals(LocalDate.of(2026, 12, 1))) throw new AssertionError("delivery must retain deadline follow-up");
    System.out.println("business decision test passed");
  }
}
