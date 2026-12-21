-- Published questions are immutable so a later revision cannot change old scores.
CREATE TABLE quiz_question (
    id INTEGER PRIMARY KEY,
    skill VARCHAR(60) NOT NULL REFERENCES skill(name),
    prompt VARCHAR(300) NOT NULL,
    choice_a VARCHAR(140) NOT NULL,
    choice_b VARCHAR(140) NOT NULL,
    choice_c VARCHAR(140) NOT NULL,
    correct_index INTEGER NOT NULL CHECK (correct_index BETWEEN 0 AND 2),
    rationale VARCHAR(300) NOT NULL
);
CREATE TABLE skill_verification (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    career VARCHAR(60) NOT NULL REFERENCES career_path(name),
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX ix_check_history ON skill_verification(user_id, submitted_at);
CREATE TABLE verification_item (
    verification_id UUID REFERENCES skill_verification(id) ON DELETE CASCADE,
    position_no INTEGER CHECK (position_no BETWEEN 0 AND 2),
    question_id INTEGER NOT NULL REFERENCES quiz_question(id),
    answer_index INTEGER CHECK (answer_index BETWEEN 0 AND 2),
    PRIMARY KEY(verification_id, position_no),
    UNIQUE(verification_id, question_id)
);

INSERT INTO quiz_question VALUES
(1,'Java','Two distinct String objects hold the same text. Which expression compares their content?','a == b','a.equals(b)','a = b',1,'String.equals compares characters. The == operator compares object identities.'),
(2,'SQL','Which join keeps every left row even if no right row matches it?','INNER JOIN','CROSS JOIN','LEFT JOIN',2,'An unmatched left row still appears, with NULL in the right columns.'),
(3,'REST APIs','A resource was created by a POST request. Which HTTP code specifically means Created?','201','204','409',0,'201 indicates creation. The Location header can identify the new resource.'),
(4,'Git','Which command puts a changed file into the staging area?','git log file','git add file','git fetch',1,'git add records the selected content for the next commit.'),
(5,'Spring Boot','What does a Spring Boot starter provide?','A database backup','A production server account','A coordinated set of dependencies',2,'A starter groups dependencies for a capability such as web MVC or validation.'),
(6,'JUnit','Which assertion checks that a specific exception is thrown?','assertThrows','assertNotNull','assertEquals',0,'assertThrows runs the supplied executable and checks the exception type.'),
(7,'HTML','What attribute on a label explicitly associates it with the id of an input?','name','for','title',1,'The for value matches the input id and lets the label focus or activate the input.'),
(8,'CSS','Which declaration makes an element a grid container?','display: grid','position: grid','layout: columns',0,'display: grid lays out direct children as grid items.'),
(9,'JavaScript','Which array method returns only the elements passing a test?','map','some','filter',2,'filter returns a new array of matching values. some returns a boolean.'),
(10,'React','Which key helps React track a student row when the list is sorted?','A new random number','The permanent student ID','The current row index',1,'A stable unique key preserves row identity through sorting and insertion.'),
(11,'Python','Which expression gets the final item of a nonempty list named marks?','marks[-1]','marks[1]','marks[len(marks)]',0,'Negative indices count from the end. The last positive index is length minus one.'),
(12,'Statistics','Which measure of centre is less sensitive than the mean to one extreme outlier?','Range','Variance','Median',2,'The median depends on the central rank in the ordered data.'),
(13,'Pandas','Which operation splits rows into batches by department for aggregation?','df.dropna()','df.groupby("department")','df.head()',1,'groupby lets you aggregate each department separately.'),
(14,'Machine Learning','When fitting a scaler for model evaluation, which split supplies its parameters?','Training only','Test only','Training and test combined',0,'Fitting preprocessing on the test data leaks information into training.'),
(15,'Deep Learning','Training loss keeps falling while validation loss rises. What is the likely concern?','Improved generalisation','Faster inference','Overfitting',2,'A widening gap can indicate that the model is fitting training-specific patterns.'),
(16,'Docker','What is a running instance of an image called?','Registry','Container','Dockerfile',1,'An image is a template. A container is its runnable instance.'),
(17,'RAG','Which step supplies relevant external passages before generation?','Retrieval','Token counting','Model quantisation',0,'Retrieval selects evidence to include in the prompt. Check citations against those passages.'),
(18,'Spring AI','Which Spring AI interface offers a fluent API for prompts and model calls?','JdbcClient','EntityManager','ChatClient',2,'ChatClient constructs prompts and calls the configured chat model.'),
(19,'Generative AI','How should a service handle a model response with a missing required field?','Invent the field','Reject it and use a validated fallback','Trust the response unchanged',1,'Schema and business validation protect downstream code from incomplete output.'),
(20,'Excel','Which reference keeps both column and row fixed when a formula is copied?','$B$2','B2','B$2',0,'An absolute reference places a dollar sign before both parts.'),
(21,'Power BI','Which visual allows a reader to filter report data by selecting a value?','Text box','Image','Slicer',2,'A slicer filters other visuals according to the selected values and configured interactions.'),
(22,'Data Visualisation','To compare counts across unrelated branches, which simple chart is usually clearest?','Line chart','Bar chart','Scatter plot',1,'Bar lengths on a common baseline support comparisons across discrete categories.'),
(23,'Linux','Which command prints the current working directory?','pwd','cd','ls',0,'pwd prints the working directory. cd changes it and ls lists entries.'),
(24,'Networking','Which system resolves a website hostname to an IP address?','HTML','TLS','DNS',2,'A DNS lookup can return address records used to establish the connection.'),
(25,'AWS','A service must only read objects from one S3 bucket. Which grant follows least privilege?','Administrator access','GetObject on the needed object paths','Write access to every bucket',1,'Restrict both the allowed actions and their resource paths.'),
(26,'Terraform','Which command previews proposed infrastructure changes without applying them?','terraform plan','terraform apply','terraform destroy',0,'A plan shows proposed changes before an apply operation.'),
(27,'CI/CD','What should a required CI check do when a unit test fails?','Publish the release','Skip all later test runs','Fail the check and report the error',2,'A failing required check stops a broken change progressing through the configured gate.'),
(28,'Kubernetes','Which probe tells Kubernetes whether a pod is ready to serve traffic?','Liveness','Readiness','Startup',1,'A failed readiness probe normally removes the pod from eligible Service endpoints.'),
(29,'Kotlin','Which type explicitly permits a null String value?','String?','String','String!!',0,'Adding ? to the type permits null and requires a safe handling strategy.'),
(30,'Android','Where should a long network request run in an Android app?','On the UI thread','Inside a layout calculation','Off the main thread',2,'Blocking the main thread can freeze the interface. Use asynchronous work.'),
(31,'Jetpack Compose','Which API retains a value across recompositions of the same composable instance?','println','remember','setContent',1,'remember stores a value while the composable remains in the composition.');
