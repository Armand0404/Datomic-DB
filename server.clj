(ns server
  (:require [datomic.api :as d]
            [db :as db]))

(defn- next-id
  "Finds the lowest unused ID starting at 101 using Datalog query."
  [db-val]
  (let [existing-ids (d/q '[:find [?id ...]
                            :where [_ :server/id ?id]]
                          db-val)
        id-set       (set existing-ids)]
    (first (remove id-set (iterate inc 101)))))

(defn get-all
  "Returns all servers from Datomic."
  [conn]
  (let [db-val (d/db conn)
        results (d/q '[:find [(pull ?e [:server/id :server/name]) ...]
                       :where [?e :server/id _]]
                     db-val)]
    (or results [])))

(defn get
  "Gets server(s) by ID or Name from Datomic."
  ([conn] (get-all conn))
  ([conn identifier]
   (let [db-val (d/db conn)
         ;; Query using Datalog pattern matching
         matches (d/q '[:find [(pull ?e [:server/id :server/name]) ...]
                        :in $ ?ident
                        :where (or [?e :server/id ?ident]
                                   [?e :server/name ?ident])]
                      db-val identifier)]
     (case (count matches)
       0 []
       1 (first matches)
       matches))))

(defn add
  "Adds a server by name with an auto-assigned ID."
  [conn server-name]
  (let [db-val  (d/db conn)
        new-id  (next-id db-val)
        tx-data [{:server/id   new-id
                  :server/name server-name}]
        ;; Transact write to Datomic
        tx-result @(d/transact conn tx-data)]
    {:status 200 :data tx-data}))

(defn delete
  "Removes a server by ID or Name."
  [conn identifier]
  (let [match (get conn identifier)]
    (cond
      ;; Single server map found -> Retract the entity from Datomic
      (map? match)
      (let [target-id (:server/id match)
            ;; [:db/retractEntity lookup-ref] retracts all attributes for entity
            tx-result @(d/transact conn [[:db/retractEntity [:server/id target-id]]])]
        {:status 200 :removed target-id})

      ;; Multiple matches by name -> Conflict
      (and (vector? match) (> (count match) 1))
      (throw (ex-info (str "Multiple servers found matching '" identifier "'. Please select a specific server ID.")
                      {:status 409 :matches match :identifier identifier}))

      ;; 0 matches -> Not Found
      :else
      (throw (ex-info (str "Not found: " identifier) {:status 404 :target identifier})))))